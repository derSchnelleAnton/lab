package edu.mci.labgroup3.gameserver.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.test_support.RecordingWebSocketSession;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class MessageSenderTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final OffsetDateTime TIME = OffsetDateTime.of(2027, 1, 2, 12, 0, 0, 0, ZoneOffset.UTC);
    private static final int STALL_SECONDS = 20;

    private final MessageSender sender = new MessageSender(MAPPER);
    private final RecordingWebSocketSession aliceRecorder = new RecordingWebSocketSession();
    private final RecordingWebSocketSession bobRecorder = new RecordingWebSocketSession();
    private final WebSocketSession aliceSession = aliceRecorder.create("alice");
    private final WebSocketSession bobSession = bobRecorder.create("bob");
    private final ClientConnection alice = new ClientConnection(aliceSession);
    private final ClientConnection bob = new ClientConnection(bobSession);
    private final CountDownLatch releaseStalledClient = new CountDownLatch(1);

    @AfterEach
    void closeConnections() {
        releaseStalledClient.countDown();
        alice.close(CloseStatus.NORMAL);
        bob.close(CloseStatus.NORMAL);
    }

    @Test
    @DisplayName("SCH-S-17: an error reaches only its causer and carries code, message and type")
    void sendsErrorOnlyToCauser() {
        sender.sendError(alice, ErrorCode.INVALID_COMMAND, "Unreadable message", "CONNECT");
        sender.send(bob, serverInfo("marker"));

        await().until(() -> aliceRecorder.outgoing().size() == 1 && bobRecorder.outgoing().size() == 1);
        JsonNode error = MAPPER.readTree(aliceRecorder.outgoing().getFirst());
        assertThat(error.path("type").asString()).isEqualTo("ERROR");
        assertThat(error.path("data").path("errorCode").asString()).isEqualTo("INVALID_COMMAND");
        assertThat(error.path("data").path("message").asString()).isEqualTo("Unreadable message");
        assertThat(error.path("data").path("correlationType").asString()).isEqualTo("CONNECT");
        assertThat(bobRecorder.outgoing().getFirst()).contains("SERVER_INFO");
    }

    @Test
    @DisplayName("SA-01: a broken connection does not stop a broadcast to the others")
    void continuesWhenOneReceiverFails() throws IOException {
        doThrow(new IOException("connection reset")).when(aliceSession).sendMessage(any());

        sender.broadcast(List.of(alice, bob), serverInfo("hello"));

        await().until(() -> bobRecorder.outgoing().size() == 1);
        assertThat(bobRecorder.outgoing().getFirst()).contains("hello");
    }

    @Test
    @DisplayName("SA-01: a stalled client delays neither the sender nor the other clients")
    void isNotBlockedByStalledReceiver() throws IOException {
        stall(aliceSession);

        sender.broadcast(List.of(alice, bob), serverInfo("first"));
        sender.broadcast(List.of(alice, bob), serverInfo("second"));
        sender.broadcast(List.of(alice, bob), serverInfo("third"));

        await().until(() -> bobRecorder.outgoing().size() == 3);
        assertThat(bobRecorder.outgoing())
                .extracting(json -> MAPPER.readTree(json).path("data").path("motd").asString())
                .containsExactly("first", "second", "third");
    }

    @Test
    @DisplayName("SA-01: a client that stops reading is disconnected once its queue is full")
    void closesConnectionOnQueueOverflow() throws IOException {
        int queueCapacity = 2;
        stall(aliceSession);
        ClientConnection stalled = new ClientConnection(aliceSession, queueCapacity);

        // One message can already be in the blocked write, so capacity + 2 always overflows.
        for (int i = 0; i < queueCapacity + 2; i++) {
            sender.broadcast(List.of(stalled, bob), serverInfo("message " + i));
        }

        verify(aliceSession, timeout(2000)).close(any(CloseStatus.class));
        await().until(() -> bobRecorder.outgoing().size() == queueCapacity + 2);
        assertThat(bob.isOpen()).isTrue();
    }

    private void stall(WebSocketSession session) throws IOException {
        doAnswer(invocation -> {
            releaseStalledClient.await(STALL_SECONDS, TimeUnit.SECONDS);
            return null;
        }).when(session).sendMessage(any());
    }

    private static ServerInfo serverInfo(String motd) {
        return new ServerInfo(new ServerInfo.ServerInfoData("1.0", TIME, motd));
    }
}
