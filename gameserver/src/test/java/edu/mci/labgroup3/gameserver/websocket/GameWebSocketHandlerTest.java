package edu.mci.labgroup3.gameserver.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.protocol.messages.ClientMessages;
import edu.mci.labgroup3.gameserver.GameServerProperties;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.ConnectionLossListener;
import edu.mci.labgroup3.gameserver.connection.ConnectionRegistry;
import edu.mci.labgroup3.gameserver.connection.LoginWindow;
import edu.mci.labgroup3.gameserver.connection.StateLock;
import edu.mci.labgroup3.gameserver.test_support.RecordingWebSocketSession;

class GameWebSocketHandlerTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final String INTERNAL_DETAIL = "internal detail";

    private final ConnectionRegistry connectionRegistry = new ConnectionRegistry();
    private final LoginWindow loginWindow = mock(LoginWindow.class);
    private final CommandDispatcher dispatcher = mock(CommandDispatcher.class);
    private final ConnectionLossListener connectionLossListener = mock(ConnectionLossListener.class);
    private final StateLock stateLock = new StateLock();
    private final GameWebSocketHandler handler = new GameWebSocketHandler(
            connectionRegistry,
            new MessageReader(MAPPER),
            new MessageSender(MAPPER),
            dispatcher,
            loginWindow,
            new GameServerProperties(Duration.ofSeconds(10), "1.0", "Hello"),
            Clock.fixed(Instant.parse("2027-01-02T12:00:00Z"), ZoneOffset.UTC),
            stateLock,
            connectionLossListener);

    @Test
    @DisplayName("SA-01: an unexpected exception is answered with GENERAL_ERROR without internal details")
    void answersUnexpectedException() throws Exception {
        RecordingWebSocketSession recorder = new RecordingWebSocketSession();
        WebSocketSession session = recorder.create("session-1");
        doThrow(new IllegalStateException(INTERNAL_DETAIL)).when(dispatcher).dispatch(any(), any());
        handler.afterConnectionEstablished(session);

        handler.handleMessage(session, new TextMessage(ClientMessages.passMove()));

        await().until(() -> recorder.outgoing().size() == 2);
        JsonNode error = MAPPER.readTree(recorder.outgoing().getLast());
        assertThat(error.path("type").asString()).isEqualTo("ERROR");
        assertThat(error.path("data").path("errorCode").asString()).isEqualTo("GENERAL_ERROR");
        assertThat(error.path("data").path("correlationType").asString()).isEqualTo("PASS_MOVE");
        assertThat(recorder.outgoing().getLast()).doesNotContain(INTERNAL_DETAIL);
    }

    @Test
    @DisplayName("SCH-C-01: a disconnect removes the connection and ends its login window")
    void releasesConnectionOnDisconnect() {
        WebSocketSession session = new RecordingWebSocketSession().create("session-1");
        handler.afterConnectionEstablished(session);

        handler.afterConnectionClosed(session, CloseStatus.GOING_AWAY);

        verify(loginWindow).cancel(argThat(connection -> connection.getId().equals("session-1")));
        assertThat(connectionRegistry.findAll()).isEmpty();
    }

    @Test
    @DisplayName("SA-01: a transport error removes the connection and ends its login window")
    void releasesConnectionOnTransportError() {
        WebSocketSession session = new RecordingWebSocketSession().create("session-1");
        handler.afterConnectionEstablished(session);

        handler.handleTransportError(session, new IOException("connection reset"));

        verify(loginWindow).cancel(argThat(connection -> connection.getId().equals("session-1")));
        assertThat(connectionRegistry.findAll()).isEmpty();
    }

    @Test
    @DisplayName("SA-01: a transport error followed by the close reports the connection loss only once")
    void reportsConnectionLossOnce() {
        WebSocketSession session = new RecordingWebSocketSession().create("session-1");
        handler.afterConnectionEstablished(session);

        handler.handleTransportError(session, new IOException("connection reset"));
        handler.afterConnectionClosed(session, CloseStatus.NO_CLOSE_FRAME);

        verify(connectionLossListener)
                .onConnectionLost(argThat(connection -> connection.getId().equals("session-1")));
    }

    @Test
    @DisplayName("SA-01: a lost connection already counts as closed when the loss is reported")
    void closesConnectionBeforeReportingLoss() {
        // Otherwise a CONNECT that is still waiting could log in a player on the lost connection.
        AtomicBoolean isOpenDuringReport = new AtomicBoolean(true);
        doAnswer(invocation -> {
            isOpenDuringReport.set(invocation.<ClientConnection>getArgument(0).isOpen());
            return null;
        }).when(connectionLossListener).onConnectionLost(any());
        WebSocketSession session = new RecordingWebSocketSession().create("session-1");
        handler.afterConnectionEstablished(session);

        handler.handleTransportError(session, new IOException("connection reset"));

        assertThat(isOpenDuringReport).isFalse();
    }

    @Test
    @DisplayName("SA-01: a connection loss is reported only after a running state change has finished")
    void reportsConnectionLossUnderStateLock() {
        // Otherwise a loss during a login would be missed and the player would stay connected forever.
        WebSocketSession session = new RecordingWebSocketSession().create("session-1");
        handler.afterConnectionEstablished(session);

        stateLock.execute(() -> {
            Thread.startVirtualThread(() -> handler.afterConnectionClosed(session, CloseStatus.NORMAL));
            verify(connectionLossListener, after(300).never()).onConnectionLost(any());
        });

        verify(connectionLossListener, timeout(5000)).onConnectionLost(any());
    }
}
