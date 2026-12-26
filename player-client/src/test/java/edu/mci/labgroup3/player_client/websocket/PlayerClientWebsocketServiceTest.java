package edu.mci.labgroup3.player_client.websocket;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerClientWebsocketServiceTest {

    private static final String USERNAME = "Anna";
    private static final String SERVER_INFO_JSON = """
            {
              "type": "SERVER_INFO",
              "data": {
                "serverVersion": "1.0.0",
                "serverTime": "2026-12-24T12:00:00+01:00",
                "motd": "Welcome"
              }
            }
            """;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Mock
    private WebSocketSession session;
    @Mock
    private ConnectionListener listener;

    private PlayerClientWebsocketService service;

    @BeforeEach
    void setUp() {
        service = new PlayerClientWebsocketService(objectMapper);
    }

    @Test
    void connectUsesHostPortAndGamePath() {
        URI uri = connect(CompletableFuture.completedFuture(session));

        assertThat(uri).isEqualTo(URI.create("ws://localhost:8080/game"));
        verifyNoInteractions(listener);
    }

    @Test
    void connectReportsErrorIfServerIsUnreachable() {
        connect(CompletableFuture.failedFuture(new ConnectException("Connection refused")));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void serverInfoIsAnsweredWithConnect() throws IOException {
        establishConnection();

        receive(SERVER_INFO_JSON);

        ArgumentCaptor<TextMessage> sent = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(sent.capture());
        JsonNode json = objectMapper.readTree(sent.getValue().getPayload());
        assertThat(json.path("type").asString()).isEqualTo("CONNECT");
        assertThat(json.path("data").path("username").asString()).isEqualTo(USERNAME);
        verifyNoInteractions(listener);
    }

    @Test
    void failedSendIsReported() throws IOException {
        establishConnection();
        doThrow(new IOException("Broken pipe")).when(session).sendMessage(any());

        receive(SERVER_INFO_JSON);

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void connectAckIsPassedToListener() {
        establishConnection();
        ConnectAck.ConnectAckData playerData = new ConnectAck.ConnectAckData(
                "player-1", USERNAME, PlayerColor.values()[0], true, "token-123");

        receive(objectMapper.writeValueAsString(new ConnectAck(playerData)));

        verify(listener).onConnectAck(playerData);
        verifyNoMoreInteractions(listener);
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void gameErrorIsPassedToListener(ErrorCode errorCode) {
        establishConnection();

        receive(errorJson(errorCode.getCode()));

        verify(listener).onError(errorCode.getCode());
        verify(listener, never()).onConnectAck(any());
    }

    @Test
    void unknownErrorCodeIsReportedAsGeneralError() {
        establishConnection();

        receive(errorJson("DOES_NOT_EXIST"));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void unknownMessageTypeIsIgnored() throws IOException {
        establishConnection();

        receive("""
                {"type": "DOES_NOT_EXIST", "data": {}}
                """);

        verifyNoInteractions(listener);
        verify(session, never()).sendMessage(any());
    }

    @Test
    void invalidJsonIsReported() {
        establishConnection();

        receive("this is not json");

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void transportErrorIsReported() {
        establishConnection();

        service.handleTransportError(session, new IOException("Connection reset"));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    // ---------------------- private helper methods ----------------------

    private void establishConnection() {
        connect(CompletableFuture.completedFuture(session));
        service.afterConnectionEstablished(session);
    }

    private URI connect(CompletableFuture<WebSocketSession> result) {
        try (MockedConstruction<StandardWebSocketClient> clients = mockConstruction(
                StandardWebSocketClient.class,
                (client, _) -> when(client.execute(
                        any(WebSocketHandler.class), any(WebSocketHttpHeaders.class), any(URI.class)))
                        .thenReturn(result))) {

            service.connect("localhost", "8080", USERNAME, listener);

            ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
            verify(clients.constructed().getFirst())
                    .execute(eq(service), any(WebSocketHttpHeaders.class), uri.capture());
            return uri.getValue();
        }
    }

    private void receive(String json) {
        service.handleTextMessage(session, new TextMessage(json));
    }

    private static String errorJson(String errorCode) {
        return """
                {
                  "type": "ERROR",
                  "data": {
                    "errorCode": "%s",
                    "message": "Test message",
                    "correlationType": "CONNECT"
                  }
                }
                """.formatted(errorCode);
    }
}
