package edu.mci.labgroup3.gameserver.connection;

import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * One connection of a client. Messages are written by a virtual thread, so that a slow client never blocks the
 * caller. This class is thread-safe.
 *
 * <p>Implements SCH-S-01 and SA-01.
 */
@Slf4j
public class ClientConnection {

    private static final int DEFAULT_QUEUE_CAPACITY = 256;

    private final WebSocketSession session;
    private final int queueCapacity;
    private final Object monitor = new Object();
    private final Queue<String> pendingMessages = new ArrayDeque<>();
    /** Set as soon as the connection is closing; no further messages are accepted then. */
    private CloseStatus closeStatus;
    /** An aborted connection is closed by whoever aborted it, without sending what is left. */
    private boolean isAborted;
    private boolean isWriting;
    private volatile String playerId;

    /**
     * Wraps a session with the default queue capacity.
     *
     * @param session session of the client
     */
    public ClientConnection(WebSocketSession session) {
        this(session, DEFAULT_QUEUE_CAPACITY);
    }

    /**
     * Wraps a session.
     *
     * @param session session of the client
     * @param queueCapacity number of messages that may wait for a slow client
     * @throws IllegalArgumentException if the capacity is not positive
     */
    public ClientConnection(WebSocketSession session, int queueCapacity) {
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("Queue capacity must be positive: " + queueCapacity);
        }
        this.session = session;
        this.queueCapacity = queueCapacity;
    }

    /**
     * Returns the id of the connection.
     *
     * @return id of the session
     */
    public String getId() {
        return session.getId();
    }

    /**
     * Returns the player who logged in on this connection.
     *
     * @return player id, empty before the login
     */
    public Optional<String> getPlayerId() {
        return Optional.ofNullable(playerId);
    }

    /**
     * Binds the connection to a player after the login.
     *
     * @param newPlayerId id of the player
     * @throws IllegalStateException if the connection already belongs to a player
     */
    public void assignPlayerId(String newPlayerId) {
        synchronized (monitor) {
            if (playerId != null) {
                throw new IllegalStateException("Connection " + getId() + " already belongs to " + playerId);
            }
            playerId = newPlayerId;
        }
    }

    /**
     * Checks whether messages can still be sent.
     *
     * @return true while neither side has closed the connection
     */
    public boolean isOpen() {
        synchronized (monitor) {
            return closeStatus == null && session.isOpen();
        }
    }

    /**
     * Queues a message without blocking. Messages keep their order. A connection whose queue is full is closed.
     * Messages for a closing connection are discarded.
     *
     * @param json serialized message
     */
    public void send(String json) {
        synchronized (monitor) {
            if (closeStatus != null) {
                return;
            }
            if (pendingMessages.size() < queueCapacity) {
                pendingMessages.add(json);
                startWriterIfIdle();
                return;
            }
            abort(CloseStatus.SERVICE_OVERLOAD);
        }
        log.warn("Closing slow connection: connection={}, queueCapacity={}", getId(), queueCapacity);
        // The writer may be stuck in a write, and closing the session may block as well.
        Thread.ofVirtual().start(() -> closeSession(CloseStatus.SERVICE_OVERLOAD));
    }

    /**
     * Closes the connection after the queued messages were sent. Does not block.
     *
     * @param status reason sent to the client
     */
    public void close(CloseStatus status) {
        synchronized (monitor) {
            if (closeStatus != null) {
                return;
            }
            closeStatus = status;
            startWriterIfIdle();
        }
    }

    private void startWriterIfIdle() {
        if (!isWriting) {
            isWriting = true;
            Thread.ofVirtual().name("ws-writer-" + getId()).start(this::writePendingMessages);
        }
    }

    /**
     * Entry point of the writer thread. The thread ends as soon as there is nothing left to do, so that no thread
     * outlives its connection.
     */
    private void writePendingMessages() {
        while (true) {
            String json;
            CloseStatus dueStatus = null;
            synchronized (monitor) {
                json = pendingMessages.poll();
                if (json == null) {
                    isWriting = false;
                    if (!isAborted) {
                        dueStatus = closeStatus;
                    }
                }
            }
            if (json == null) {
                if (dueStatus != null) {
                    closeSession(dueStatus);
                }
                return;
            }
            try {
                session.sendMessage(new TextMessage(json));
            } catch (Exception exception) {
                handleFailedWrite(exception);
                return;
            }
        }
    }

    private void handleFailedWrite(Exception cause) {
        boolean wasAborted;
        synchronized (monitor) {
            wasAborted = isAborted;
            abort(CloseStatus.SERVER_ERROR);
            isWriting = false;
        }
        if (!wasAborted) {
            log.info("Write failed, closing connection: connection={}, reason={}", getId(), cause.toString());
            closeSession(CloseStatus.SERVER_ERROR);
        }
    }

    private void abort(CloseStatus status) {
        closeStatus = status;
        isAborted = true;
        pendingMessages.clear();
    }

    private void closeSession(CloseStatus status) {
        try {
            session.close(status);
        } catch (Exception exception) {
            log.warn("Closing the session failed: connection={}", getId(), exception);
        }
    }
}
