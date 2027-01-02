package edu.mci.labgroup3.gameserver.connection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.InOrder;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import edu.mci.labgroup3.gameserver.test_support.RecordingWebSocketSession;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ClientConnectionTest {

    private static final int TIMEOUT_MILLISECONDS = 2000;

    private final RecordingWebSocketSession recorder = new RecordingWebSocketSession();
    private final WebSocketSession session = recorder.create("session-1");
    private final ClientConnection connection = new ClientConnection(session);

    @Test
    @DisplayName("SA-01: messages queued before a normal close still reach the client")
    void sendsQueuedMessagesBeforeClose() throws IOException {
        CountDownLatch releaseWrites = new CountDownLatch(1);
        doAnswer(invocation -> releaseWrites.await(TIMEOUT_MILLISECONDS, TimeUnit.MILLISECONDS))
                .when(session).sendMessage(any());

        connection.send("first");
        connection.send("second");
        connection.close(CloseStatus.NORMAL);
        releaseWrites.countDown();

        verify(session, timeout(TIMEOUT_MILLISECONDS)).close(CloseStatus.NORMAL);
        InOrder order = inOrder(session);
        order.verify(session).sendMessage(new TextMessage("first"));
        order.verify(session).sendMessage(new TextMessage("second"));
        order.verify(session).close(CloseStatus.NORMAL);
    }

    @Test
    @DisplayName("SA-01: a message after the close is discarded and the connection counts as closed")
    void discardsMessagesAfterClose() throws IOException {
        connection.close(CloseStatus.NORMAL);

        connection.send("too late");

        verify(session, timeout(TIMEOUT_MILLISECONDS)).close(CloseStatus.NORMAL);
        assertThat(connection.isOpen()).isFalse();
        assertThat(recorder.outgoing()).isEmpty();
    }

    @Test
    @DisplayName("SA-01: a failed write closes the connection exactly once")
    void closesOnceAfterFailedWrite() throws IOException {
        doThrow(new IOException("connection reset")).when(session).sendMessage(any());

        connection.send("lost");

        await().until(() -> !connection.isOpen());
        connection.close(CloseStatus.NORMAL);
        verify(session, after(200)).close(any(CloseStatus.class));
    }
}
