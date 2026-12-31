package edu.mci.labgroup3.player_client.websocket;

import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.ws_client.*;
import edu.mci.labgroup3.common.protocol.messages.ws_server.*;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.WebSocketContainer;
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
    private static final int MAX_INCOMING_MESSAGE_CHARS = 512 * 1024;

    private static final Map<String, Class<? extends WSServerSendable>> MESSAGE_TYPES = Map.of(
            ServerInfo.TYPE, ServerInfo.class,
            ConnectAck.TYPE, ConnectAck.class,
            LobbyState.TYPE, LobbyState.class,
            LobbySettings.TYPE, LobbySettings.class,
            GameStarted.TYPE, GameStarted.class,
            GameStateUpdate.TYPE, GameStateUpdate.class,
            GameError.TYPE, GameError.class);

    private final List<Consumer<GameError.ErrorData>> commandErrorListeners = new CopyOnWriteArrayList<>();

    private final ObjectMapper objectMapper;

    private volatile WebSocketSession session;
    private volatile String username;
    private volatile ConnectionListener listener;

    private final List<Consumer<LobbyState.LobbyStateData>> lobbyStateListeners = new CopyOnWriteArrayList<>();
    @Getter private volatile LobbyState.LobbyStateData currentLobbyState;

    private final List<Consumer<LobbySettings.LobbySettingsData>> lobbySettingsListeners = new CopyOnWriteArrayList<>();
    @Getter private volatile LobbySettings.LobbySettingsData currentLobbySettings;

    private final List<Consumer<GameStarted.GameStartedData>> gameStartedListeners = new CopyOnWriteArrayList<>();
    @Getter private volatile GameStarted.GameStartedData currentGame;

    private final List<Consumer<GameStateUpdate.GameStateUpdateData>> gameStateListeners = new CopyOnWriteArrayList<>();
    @Getter private volatile GameStateUpdate.GameStateUpdateData currentGameState;

    private final List<Consumer<String>> errorListeners = new CopyOnWriteArrayList<>();
    private volatile boolean startPending;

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
            notifyError(ErrorCode.GENERAL_ERROR.getCode());
        }
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
        log.error("Websocket connection failed", exception);
        notifyError(ErrorCode.GENERAL_ERROR.getCode());
    }

    public void connect(String host, String port, String username, ConnectionListener listener) {
        this.username = username;
        this.listener = listener;
        this.currentLobbyState = null;
        this.currentLobbySettings = null;
        this.currentGame = null;
        this.currentGameState = null;
        this.startPending = false;

        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        container.setDefaultMaxTextMessageBufferSize(MAX_INCOMING_MESSAGE_CHARS);

        new StandardWebSocketClient(container)
                .execute(this, new WebSocketHttpHeaders(), configureURI(host, port))
                .whenComplete((_, error) -> {
                            if (error != null) {
                                log.error("Could not connect to {}:{}", host, port, error);
                                notifyError(ErrorCode.GENERAL_ERROR.getCode());
                            }
                        }
                );
    }

    public void startGame(GameSettings settings) {
        startPending = true;
        sendMessage(new UpdateLobbySettings(new UpdateLobbySettings.UpdateLobbySettingsData(settings)));
    }

    public void pushTile(Coordinates position, Direction direction, Rotation rotation) {
        sendMessage(new PushTile(new PushTile.PushTileData(
                position.getRow(), position.getColumn(), rotation, direction)));
    }

    public void moveFigure(Coordinates target) {
        sendMessage(new MoveFigure(new MoveFigure.MoveFigureData(target)));
    }

    public void passMove() {
        sendMessage(new PassMove(new EmptyData()));
    }

    public Registration addLobbyStateListener(Consumer<LobbyState.LobbyStateData> lobbyStateListener) {
        lobbyStateListeners.add(lobbyStateListener);
        return () -> lobbyStateListeners.remove(lobbyStateListener);
    }

    public Registration addLobbySettingsListener(Consumer<LobbySettings.LobbySettingsData> lobbySettingsListener) {
        lobbySettingsListeners.add(lobbySettingsListener);
        return () -> lobbySettingsListeners.remove(lobbySettingsListener);
    }

    public Registration addGameStartedListener(Consumer<GameStarted.GameStartedData> gameStartedListener) {
        gameStartedListeners.add(gameStartedListener);
        return () -> gameStartedListeners.remove(gameStartedListener);
    }

    public Registration addGameStateListener(Consumer<GameStateUpdate.GameStateUpdateData> gameStateListener) {
        gameStateListeners.add(gameStateListener);
        return () -> gameStateListeners.remove(gameStateListener);
    }

    public Registration addErrorListener(Consumer<String> errorListener) {
        errorListeners.add(errorListener);
        return () -> errorListeners.remove(errorListener);
    }

    public Registration addCommandErrorListener(Consumer<GameError.ErrorData> commandErrorListener) {
        commandErrorListeners.add(commandErrorListener);
        return () -> commandErrorListeners.remove(commandErrorListener);
    }

    private void sendMessage(WSClientSendable message) {
        try {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        } catch (IOException | JacksonException | IllegalStateException | SessionLimitExceededException ex) {
            log.error("Could not send message {}", message.getClass().getSimpleName(), ex);
            notifyError(ErrorCode.GENERAL_ERROR.getCode());
        }
    }

    private void receiveMessage(WSServerSendable message) {
        log.info("Received {}", message.getClass().getSimpleName());

        switch (message) {
            case ServerInfo _ -> sendMessage(new Connect(new Connect.ConnectData(username)));
            case ConnectAck connectAck -> listener.onConnectAck(connectAck.getData());
            case LobbyState lobbyState -> updateLobbyState(lobbyState.getData());
            case LobbySettings lobbySettings -> updateLobbySettings(lobbySettings.getData());
            case GameStarted gameStarted -> updateGameStarted(gameStarted.getData());
            case GameStateUpdate gameStateUpdate -> updateGameState(gameStateUpdate.getData());
            case GameError gameError -> {
                String errorCode = gameError.getData().getErrorCode().getCode();
                log.warn("Gameserver reported error {}", errorCode);
                notifyCommandError(gameError.getData());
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

    private void updateLobbySettings(LobbySettings.LobbySettingsData newSettings) {
        currentLobbySettings = newSettings;
        lobbySettingsListeners.forEach(l -> l.accept(newSettings));

        if (startPending) {
            startPending = false;
            if (currentLobbyState != null && currentLobbyState.getCanStart()) {
                sendMessage(new StartGame(new EmptyData()));
            }
        }
    }

    private void updateGameStarted(GameStarted.GameStartedData newGame) {
        currentGameState = null;
        currentGame = newGame;
        gameStartedListeners.forEach(l -> l.accept(newGame));
    }

    private void updateGameState(GameStateUpdate.GameStateUpdateData newState) {
        currentGameState = newState;
        gameStateListeners.forEach(l -> l.accept(newState));
    }

    private void notifyCommandError(GameError.ErrorData error) {
        if (commandErrorListeners.isEmpty()) {
            notifyError(error.getErrorCode().getCode());
        } else {
            commandErrorListeners.forEach(l -> l.accept(error));
        }
    }

    private void notifyError(String errorCode) {
        startPending = false;
        if (errorListeners.isEmpty()) {
            listener.onError(errorCode);
        } else {
            errorListeners.forEach(l -> l.accept(errorCode));
        }
    }
}