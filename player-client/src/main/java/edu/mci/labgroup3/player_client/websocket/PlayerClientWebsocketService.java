package edu.mci.labgroup3.player_client.websocket;

import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.SessionLimitExceededException;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Slf4j
@RequiredArgsConstructor
@Service
@VaadinSessionScope
public class PlayerClientWebsocketService extends TextWebSocketHandler {

    private static final int SEND_TIMEOUT_LIMIT_IN_MS = 10_000;
    private static final int SEND_BUFFER_SIZE_BYTES = 64 * 1024;

    private static final Map<String, Class<? extends WSServerSendable>> MESSAGE_TYPES = Map.of(
            ServerInfo.TYPE, ServerInfo.class,
            ConnectAck.TYPE, ConnectAck.class,
            LobbyState.TYPE, LobbyState.class,
            GameError.TYPE, GameError.class);

    private final ObjectMapper objectMapper;
    private final List<Consumer<LobbyState.LobbyStateData>> lobbyStateListeners = new CopyOnWriteArrayList<>();

    private volatile WebSocketSession session;
    private volatile String username;
    private volatile ConnectionListener listener;
    @Getter private volatile LobbyState.LobbyStateData currentLobbyState;

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) {
        this.session = new ConcurrentWebSocketSessionDecorator(session, SEND_TIMEOUT_LIMIT_IN_MS, SEND_BUFFER_SIZE_BYTES);
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, TextMessage textMessage) {
        try {
            JsonNode json = objectMapper.readTree(textMessage.getPayload());
            String type = json.path("type").asString();
            Class<? extends WSServerSendable> messageClass = MESSAGE_TYPES.get(type);

            if (messageClass == null) {
                log.warn("Received unknown message type {}", type);
                return;
            }
            receiveMessage(objectMapper.treeToValue(json, messageClass));
        } catch (JacksonException ex) {
            log.error("Could not read message", ex);
            listener.onError(ErrorCode.GENERAL_ERROR.getCode());
        }
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
        log.error("Websocket connection failed", exception);
        listener.onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    public void connect(String host, String port, String username, ConnectionListener listener) {
        this.username = username;
        this.listener = listener;
        this.currentLobbyState = null;

        new StandardWebSocketClient()
                .execute(this, new WebSocketHttpHeaders(), configureURI(host, port))
                .whenComplete((_, error) -> {
                            if (error != null) {
                                log.error("Could not connect to {}:{}", host, port, error);
                                listener.onError(ErrorCode.GENERAL_ERROR.getCode());
                            }
                        }
                );
    }

    public Registration addLobbyStateListener(Consumer<LobbyState.LobbyStateData> lobbyStateListener) {
        lobbyStateListeners.add(lobbyStateListener);
        return () -> lobbyStateListeners.remove(lobbyStateListener);
    }

    private void sendMessage(WSClientSendable message) {
        try {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        } catch (IOException | JacksonException | IllegalStateException | SessionLimitExceededException ex) {
            log.error("Could not send message {}", message.getClass().getSimpleName(), ex);
            listener.onError(ErrorCode.GENERAL_ERROR.getCode());
        }
    }

    private void receiveMessage(WSServerSendable message) {
        log.info("Received {}", message.getClass().getSimpleName());

        switch (message) {
            case ServerInfo _ -> sendMessage(new Connect(new Connect.ConnectData(username)));
            case ConnectAck connectAck -> listener.onConnectAck(connectAck.getData());
            case LobbyState lobbyState -> {
                updateLobbyState(lobbyState.getData());
            }
            case GameError gameError -> {
                String errorCode = gameError.getData().getErrorCode().getCode();
                log.warn("Gameserver reported error {}", errorCode);
                listener.onError(errorCode);
            }
            default -> log.warn("Unhandled message {}", message.getClass().getSimpleName());
        }
    }

    // ---------------------- private helper methods ----------------------

    private URI configureURI(String host, String port) {
        return UriComponentsBuilder.newInstance()
                .scheme("ws")
                .host(host)
                .port(port)
                .path("/game")
                .build()
                .toUri();
    }

    private void updateLobbyState(LobbyState.LobbyStateData newState) {
        currentLobbyState = newState;
        lobbyStateListeners.forEach(l -> l.accept(newState));
    }
}
