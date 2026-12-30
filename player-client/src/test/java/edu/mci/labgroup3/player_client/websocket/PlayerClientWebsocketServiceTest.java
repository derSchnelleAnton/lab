package edu.mci.labgroup3.player_client.websocket;

import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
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
import java.util.ArrayList;
import java.util.List;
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
    private static final String LOBBY_SETTINGS_JSON = """
            {
              "type": "LOBBY_SETTINGS",
              "data": {
                "settings": {
                  "boardSize": {"rows": 7, "cols": 9},
                  "maxPlayers": 3,
                  "treasureCardCount": 6,
                  "gameDurationInSeconds": 1800,
                  "turnTimeoutInSeconds": 30,
                  "bonusSpawnInterval": 5
                },
                "defaults": {
                  "boardSize": {"rows": 7, "cols": 7},
                  "maxPlayers": 4,
                  "treasureCardCount": 6,
                  "gameDurationInSeconds": 0,
                  "turnTimeoutInSeconds": 30,
                  "bonusSpawnInterval": 3
                },
                "limits": {
                  "maxPlayers": {"minimum": 2, "maximum": 4},
                  "gameDurationInSeconds": {"minimum": 0}
                }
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

    // ---------------------- lobby state ----------------------

    @Test
    void lobbyStateIsStoredAndPassedToListeners() {
        establishConnection();
        List<LobbyState.LobbyStateData> received = new ArrayList<>();
        service.addLobbyStateListener(received::add);
        LobbyState.LobbyStateData state = lobbyState(true);

        receiveLobbyState(state);

        assertThat(received).containsExactly(state);
        assertThat(service.getCurrentLobbyState()).isEqualTo(state);
        verifyNoInteractions(listener);
    }

    @Test
    void removedLobbyStateListenerIsNotCalled() {
        establishConnection();
        List<LobbyState.LobbyStateData> received = new ArrayList<>();
        Registration registration = service.addLobbyStateListener(received::add);

        registration.remove();
        receiveLobbyState(lobbyState(true));

        assertThat(received).isEmpty();
    }

    // ---------------------- lobby settings ----------------------

    @Test
    void lobbySettingsAreStoredAndPassedToListeners() {
        establishConnection();
        List<LobbySettings.LobbySettingsData> received = new ArrayList<>();
        service.addLobbySettingsListener(received::add);

        receive(LOBBY_SETTINGS_JSON);

        assertThat(received).hasSize(1);
        assertThat(received.getFirst().getSettings()).isEqualTo(gameSettings());
        assertThat(service.getCurrentLobbySettings()).isEqualTo(received.getFirst());
        verifyNoInteractions(listener);
    }

    @Test
    void lobbySettingsLimitMayHaveNoMaximum() {
        establishConnection();

        receive(LOBBY_SETTINGS_JSON);

        var limits = service.getCurrentLobbySettings().getLimits();
        assertThat(limits.get("maxPlayers").getMaximum()).isEqualTo(4);
        assertThat(limits.get("gameDurationInSeconds").getMinimum()).isZero();
        assertThat(limits.get("gameDurationInSeconds").getMaximum()).isNull();
    }

    @Test
    void removedLobbySettingsListenerIsNotCalled() {
        establishConnection();
        List<LobbySettings.LobbySettingsData> received = new ArrayList<>();
        Registration registration = service.addLobbySettingsListener(received::add);

        registration.remove();
        receive(LOBBY_SETTINGS_JSON);

        assertThat(received).isEmpty();
    }

    @Test
    void connectDiscardsPreviousLobbyData() {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        receive(LOBBY_SETTINGS_JSON);

        establishConnection();

        assertThat(service.getCurrentLobbyState()).isNull();
        assertThat(service.getCurrentLobbySettings()).isNull();
    }

    // ---------------------- start game ----------------------

    @Test
    void startGameSendsOnlyTheSettingsFirst() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));

        service.startGame(gameSettings());

        List<JsonNode> sent = sentMessages(1);
        assertThat(sent.getFirst().path("type").asString()).isEqualTo("UPDATE_LOBBY_SETTINGS");
        JsonNode settings = sent.getFirst().path("data").path("settings");
        assertThat(objectMapper.treeToValue(settings, GameSettings.class)).isEqualTo(gameSettings());
    }

    @Test
    void confirmedSettingsStartTheGame() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(LOBBY_SETTINGS_JSON);

        JsonNode startGame = sentMessages(2).getLast();
        assertThat(startGame.path("type").asString()).isEqualTo("START_GAME");
        assertThat(startGame.path("data").isObject()).isTrue();
        assertThat(startGame.path("data").isEmpty()).isTrue();
        verifyNoInteractions(listener);
    }

    @Test
    void gameIsStartedOnlyOncePerRequest() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(LOBBY_SETTINGS_JSON);
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(2)).containsExactly("UPDATE_LOBBY_SETTINGS", "START_GAME");
    }

    @Test
    void lobbySettingsWithoutStartRequestDoNotStartTheGame() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));

        receive(LOBBY_SETTINGS_JSON);

        verify(session, never()).sendMessage(any());
    }

    @Test
    void gameIsNotStartedIfLobbyCanNoLongerStart() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receiveLobbyState(lobbyState(false));
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(1)).containsExactly("UPDATE_LOBBY_SETTINGS");
    }

    @Test
    void errorCancelsTheRequestedStart() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(1)).containsExactly("UPDATE_LOBBY_SETTINGS");
    }

    // ---------------------- error listeners ----------------------

    @Test
    void errorIsPassedToErrorListenerInsteadOfConnectionListener() {
        establishConnection();
        List<String> received = new ArrayList<>();
        service.addErrorListener(received::add);

        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));

        assertThat(received).containsExactly(ErrorCode.GENERAL_ERROR.getCode());
        verifyNoInteractions(listener);
    }

    @Test
    void errorIsPassedToConnectionListenerAfterErrorListenerIsRemoved() {
        establishConnection();
        List<String> received = new ArrayList<>();
        Registration registration = service.addErrorListener(received::add);

        registration.remove();
        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));

        assertThat(received).isEmpty();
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

    private void receiveLobbyState(LobbyState.LobbyStateData state) {
        receive(objectMapper.writeValueAsString(new LobbyState(state)));
    }

    private List<JsonNode> sentMessages(int expectedCount) throws IOException {
        ArgumentCaptor<TextMessage> sent = ArgumentCaptor.forClass(TextMessage.class);
        verify(session, times(expectedCount)).sendMessage(sent.capture());
        return sent.getAllValues().stream()
                .map(message -> objectMapper.readTree(message.getPayload()))
                .toList();
    }

    private List<String> sentTypes(int expectedCount) throws IOException {
        return sentMessages(expectedCount).stream()
                .map(json -> json.path("type").asString())
                .toList();
    }

    private static LobbyState.LobbyStateData lobbyState(boolean canStart) {
        LobbyState.LobbyStateData.Player player = new LobbyState.LobbyStateData.Player(
                "player-1", USERNAME, PlayerColor.values()[0], true, false, true);
        return new LobbyState.LobbyStateData(List.of(player), canStart);
    }

    // same values as "settings" in LOBBY_SETTINGS_JSON
    private static GameSettings gameSettings() {
        return new GameSettings(new GameSettings.BoardSize(7, 9), 3, 6, 1800, 30, 5);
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
