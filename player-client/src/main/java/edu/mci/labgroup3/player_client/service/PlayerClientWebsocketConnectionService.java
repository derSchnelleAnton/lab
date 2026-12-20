package edu.mci.labgroup3.player_client.service;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;

@Component
@VaadinSessionScope
public class PlayerClientWebsocketConnectionService {

    public interface ConnectionListener {
        void onConnectAck(ConnectAck.ConnectAckData playerData);

        void onError(String code);
    }

    private final ObjectMapper mapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private volatile WebSocket webSocket;

    public PlayerClientWebsocketConnectionService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void connect(GetActiveServersResponse server, String username, ConnectionListener listener) {
        close();
        URI uri = URI.create("ws://%s:%d/game".formatted(server.host(), server.port()));

        httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(uri, new GameSocketListener(username, listener))
                .exceptionally(ex -> {
                    listener.onError("CONNECTION_FAILED");
                    return null;
                });
    }

    @PreDestroy
    public void close() {
        WebSocket ws = webSocket;
        if (ws != null) {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "Close Websocket Connection");
            webSocket = null;
        }
    }

    private class GameSocketListener implements WebSocket.Listener {
        private final String username;
        private final ConnectionListener listener;
        private final StringBuilder buffer = new StringBuilder();

        GameSocketListener(String username, ConnectionListener listener) {
            this.username = username;
            this.listener = listener;
        }

        @Override
        public void onOpen(WebSocket ws) {
            webSocket = ws;
            try {
                Connect connect = new Connect(new Connect.ConnectData(username));
                ws.sendText(mapper.writeValueAsString(connect), true);
            } catch (Exception e) {
                listener.onError("SEND_FAILED");
            }
            ws.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                handle(buffer.toString());
                buffer.setLength(0);
            }
            ws.request(1);
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            listener.onError("CONNECTION_FAILED");
        }

        private void handle(String json) {
            try {
                JsonNode root = mapper.readTree(json);
                String type = root.path("type").asString();

                switch (type) {
                    case ConnectAck.TYPE -> {
                        ConnectAck ack = mapper.treeToValue(root, ConnectAck.class);
                        listener.onConnectAck(ack.getData());
                    }
                    case "LOBBY_FULL", "USERNAME_TAKEN", "GAME_ALREADY_STARTED" -> listener.onError(type);
                    default -> { /* SERVER_INFO, LOBBY_STATE, ... later */ }
                }
            } catch (Exception e) {
                listener.onError("INVALID_MESSAGE");
            }
        }
    }
}
