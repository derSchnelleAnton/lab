package edu.mci.labgroup3.gameserver.test_support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * This class servers as a mock version of a WebSocketSession.
 * It does not send any messages on its own but it records the messages
 * sent by the game server to this mock implementation of a player client.
 * The same class exists for the player client!
 */
public final class RecordingWebSocketSession {

    /**
     * Messages sent by the game server will be recorded here to be checked with "assert()".
     * Messages are not sent automatically. They can be generated with factories ClientMessages and ServerMessages.
     * The list is thread-safe because the game server writes on a separate thread per connection.
     */
    private final List<String> outgoing = new CopyOnWriteArrayList<>();

    public WebSocketSession create() {
        /** At runtime creates a class that immitates WebSocketSession */
        WebSocketSession session = mock(WebSocketSession.class);
        /**
         * With "doAnswer(...).when(...).sendMessage(any());" we tell Mockito to
         * call the lambda function after "invocation -> {" whenever a message is sent
         * in the WebSocketSession.
         */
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

    /** Creates an open session with the given id. */
    public WebSocketSession create(String id) {
        WebSocketSession session = create();
        lenient().when(session.getId()).thenReturn(id);
        lenient().when(session.isOpen()).thenReturn(true);
        return session;
    }

    public List<String> outgoing() {
        return List.copyOf(outgoing);
    }
}
