package edu.mci.labgroup3.gameserver.test_support;

import java.net.URI;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * A real WebSocket client for integration tests. It collects everything the game server sends.
 */
public final class WebSocketTestClient extends TextWebSocketHandler implements AutoCloseable {

    private static final int TIMEOUT_SECONDS = 5;
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final BlockingQueue<String> incoming = new LinkedBlockingQueue<>();
    private final List<String> history = new CopyOnWriteArrayList<>();
    private final CompletableFuture<CloseStatus> closeStatus = new CompletableFuture<>();
    private WebSocketSession session;

    private WebSocketTestClient() {
    }

    /** Connects to /game on the local game server. */
    public static WebSocketTestClient connect(int port) throws Exception {
        return connect(port, new WebSocketHttpHeaders());
    }

    /** Connects to /game with additional handshake headers. */
    public static WebSocketTestClient connect(int port, WebSocketHttpHeaders headers) throws Exception {
        WebSocketTestClient client = new WebSocketTestClient();
        URI uri = URI.create("ws://localhost:" + port + "/game");
        client.session = new StandardWebSocketClient().execute(client, headers, uri)
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return client;
    }

    @Override
    protected void handleTextMessage(WebSocketSession source, TextMessage message) {
        history.add(message.getPayload());
        incoming.add(message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession source, CloseStatus status) {
        closeStatus.complete(status);
    }

    public void send(String json) throws Exception {
        session.sendMessage(new TextMessage(json));
    }

    public void sendBinary(byte[] payload) throws Exception {
        session.sendMessage(new BinaryMessage(payload));
    }

    /** Waits for the next message and fails if none arrives in time. */
    public JsonNode nextMessage() throws Exception {
        String json = incoming.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (json == null) {
            throw new AssertionError("No message from the game server within " + TIMEOUT_SECONDS + " s");
        }
        return MAPPER.readTree(json);
    }

    /** Waits for the next message of a type and skips all others. */
    public JsonNode nextMessageOfType(String type) throws Exception {
        JsonNode message = nextMessage();
        while (!message.path("type").asString().equals(type)) {
            message = nextMessage();
        }
        return message;
    }

    /** All messages received so far, including those already read. */
    public List<String> history() {
        return List.copyOf(history);
    }

    /** Waits until the connection is closed and fails if it stays open. */
    public CloseStatus awaitClose() throws Exception {
        return closeStatus.get(TIMEOUT_SECONDS + 5L, TimeUnit.SECONDS);
    }

    public boolean isOpen() {
        return session.isOpen() && !closeStatus.isDone();
    }

    public boolean hasNoMessage() {
        return incoming.isEmpty();
    }

    @Override
    public void close() throws Exception {
        session.close();
    }
}
