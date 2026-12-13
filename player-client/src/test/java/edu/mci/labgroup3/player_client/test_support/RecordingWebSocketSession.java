package edu.mci.labgroup3.player_client.test_support;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * See same class in gameserver for info.
 */
public final class RecordingWebSocketSession {

    private final List<String> outgoing = new ArrayList<>();

    public WebSocketSession create() {
        WebSocketSession session = mock(WebSocketSession.class);
        try {
            doAnswer(invocation -> {
                WebSocketMessage<?> message = invocation.getArgument(0);
                outgoing.add(message.getPayload().toString());
                return null;
            }).when(session).sendMessage(any());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return session;
    }

    public List<String> outgoing() {
        return List.copyOf(outgoing);
    }
}
