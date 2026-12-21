package edu.mci.labgroup3.player_client.service;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Opens the WebSocket connection to a game server and performs the handshake:
 * SERVER_INFO is awaited, then CONNECT is sent, then CONNECT_ACK is awaited.
 * Implements FA-06 and SCH-C-01. The identifier token delivered by CONNECT_ACK is handed
 * to the listener and is never logged (SA-02, LOG-06).
 */
@Slf4j
@Component
@VaadinSessionScope
public class PlayerClientWebsocketService {

    public static final String ERROR_CONNECTION_FAILED = "CONNECTION_FAILED";
    public static final String ERROR_CONNECTION_CLOSED = "CONNECTION_CLOSED";
    public static final String ERROR_CONNECT_TIMEOUT = "CONNECT_TIMEOUT";
    public static final String ERROR_SEND_FAILED = "SEND_FAILED";
    public static final String ERROR_INVALID_MESSAGE = "INVALID_MESSAGE";

    private static final String WEBSOCKET_URI_TEMPLATE = "ws://%s:%d/game";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final String CLOSE_REASON = "Close Websocket Connection";

    private final ObjectMapper mapper;
    private final HttpClient httpClient;
    private final Duration ackTimeout;
    private volatile WebSocket webSocket;
    private volatile GameSocketListener activeListener;

    /**
     * Creates the service with a default HTTP client and a timeout of 10 seconds.
     *
     * @param mapper Jackson mapper for the protocol messages
     */
    @Autowired
    public PlayerClientWebsocketService(ObjectMapper mapper) {
        this(mapper, HttpClient.newHttpClient(), CONNECT_TIMEOUT);
    }

    PlayerClientWebsocketService(ObjectMapper mapper, HttpClient httpClient, Duration ackTimeout) {
        this.mapper = mapper;
        this.httpClient = httpClient;
        this.ackTimeout = ackTimeout;
    }

    /**
     * Receives the outcome of a connection attempt. Exactly one of the two methods is called per attempt.
     */
    public interface ConnectionListener {
        /**
         * Called when the server confirmed the login.
         *
         * @param playerData player data including the identifier token
         */
        void onConnectAck(ConnectAck.ConnectAckData playerData);

        /**
         * Called when the attempt failed.
         *
         * @param code an ErrorCode of the server or one of the ERROR_* constants
         */
        void onError(String code);
    }

    /**
     * Connects to the given server. CONNECT with the username is sent as soon as SERVER_INFO arrived.
     * A previous attempt is cancelled.
     *
     * @param server   the selected game server
     * @param username the validated username
     * @param listener receives CONNECT_ACK or an error code
     */
    public void connect(GetActiveServersResponse server, String username, ConnectionListener listener) {
        close();
        URI uri = URI.create(WEBSOCKET_URI_TEMPLATE.formatted(server.host(), server.port()));
        GameSocketListener socketListener = new GameSocketListener(username, listener);
        activeListener = socketListener;

        httpClient.newWebSocketBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .buildAsync(uri, socketListener)
                .exceptionally(error -> {
                    log.warn("WebSocket connection to {} failed: {}", uri, error.getClass().getSimpleName());
                    socketListener.fail(ERROR_CONNECTION_FAILED);
                    return null;
                });
    }

    /**
     * Cancels a running connection attempt and closes the WebSocket, if one is open.
     */
    @PreDestroy
    public void close() {
        GameSocketListener previousListener = activeListener;
        if (previousListener != null) {
            previousListener.cancel();
            activeListener = null;
        }
        WebSocket socket = webSocket;
        if (socket != null) {
            socket.sendClose(WebSocket.NORMAL_CLOSURE, CLOSE_REASON);
            webSocket = null;
        }
    }

    private class GameSocketListener implements WebSocket.Listener {
        private final String username;
        private final ConnectionListener listener;
        private final StringBuilder buffer = new StringBuilder();
        private final AtomicBoolean isFinished = new AtomicBoolean(false);
        private final AtomicBoolean isConnectSent = new AtomicBoolean(false);
        private final CompletableFuture<Void> ackDeadline = new CompletableFuture<>();

        GameSocketListener(String username, ConnectionListener listener) {
            this.username = username;
            this.listener = listener;
            ackDeadline.orTimeout(ackTimeout.toMillis(), TimeUnit.MILLISECONDS)
                    .exceptionally(error -> {
                        fail(ERROR_CONNECT_TIMEOUT);
                        return null;
                    });
        }

        @Override
        public void onOpen(WebSocket socket) {
            if (isFinished.get()) {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, CLOSE_REASON);
                return;
            }
            webSocket = socket;
            socket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean isLast) {
            buffer.append(data);
            if (isLast) {
                handleMessage(socket, buffer.toString());
                buffer.setLength(0);
            }
            socket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
            fail(ERROR_CONNECTION_CLOSED);
            return null;
        }

        @Override
        public void onError(WebSocket socket, Throwable error) {
            log.warn("WebSocket error: {}", error.getClass().getSimpleName());
            fail(ERROR_CONNECTION_FAILED);
        }

        private void handleMessage(WebSocket socket, String json) {
            try {
                JsonNode root = mapper.readTree(json);
                String type = root.path("type").asString();
                switch (type) {
                    case ServerInfo.TYPE -> sendConnect(socket);
                    case ConnectAck.TYPE -> succeed(mapper.treeToValue(root, ConnectAck.class).getData());
                    case GameError.TYPE -> fail(
                            mapper.treeToValue(root, GameError.class).getData().getErrorCode().getCode());
                    default -> log.debug("Ignoring message of type {}", type);
                }
            } catch (JacksonException e) {
                // The payload is not logged on purpose: CONNECT_ACK contains the identifier token (LOG-06).
                log.warn("Invalid message from server: {}", e.getOriginalMessage());
                fail(ERROR_INVALID_MESSAGE);
            }
        }

        private void sendConnect(WebSocket socket) {
            if (isFinished.get() || !isConnectSent.compareAndSet(false, true)) {
                return;
            }
            try {
                Connect connect = new Connect(new Connect.ConnectData(username));
                socket.sendText(mapper.writeValueAsString(connect), true);
            } catch (JacksonException e) {
                log.error("CONNECT message could not be serialized", e);
                fail(ERROR_SEND_FAILED);
            }
        }

        private void succeed(ConnectAck.ConnectAckData playerData) {
            if (isFinished.compareAndSet(false, true)) {
                ackDeadline.complete(null);
                listener.onConnectAck(playerData);
            }
        }

        private void fail(String code) {
            if (isFinished.compareAndSet(false, true)) {
                ackDeadline.complete(null);
                listener.onError(code);
                close();
            }
        }

        private void cancel() {
            isFinished.set(true);
            ackDeadline.complete(null);
        }
    }
}
