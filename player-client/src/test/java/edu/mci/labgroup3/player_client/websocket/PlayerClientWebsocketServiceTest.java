package edu.mci.labgroup3.player_client.websocket;

import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static edu.mci.labgroup3.player_client.test_support.TestMessages.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerClientWebsocketServiceTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Mock
    private WebSocketSession session;
    @Mock
    private ConnectionListener listener;

    private PlayerClientWebsocketService service;

    @BeforeEach
    void setUp() {
        service = new PlayerClientWebsocketService(objectMapper);
    }

    @Test
    void connectUsesHostPortAndGamePath() {
        URI uri = connect(CompletableFuture.completedFuture(session));

        assertThat(uri).isEqualTo(URI.create("ws://localhost:8080/game"));
        verifyNoInteractions(listener);
    }

    @Test
    void connectReportsErrorIfServerIsUnreachable() {
        connect(CompletableFuture.failedFuture(new ConnectException("Connection refused")));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void serverInfoIsAnsweredWithConnect() throws IOException {
        establishConnection();

        receive(SERVER_INFO_JSON);

        ArgumentCaptor<TextMessage> sent = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(sent.capture());
        JsonNode json = objectMapper.readTree(sent.getValue().getPayload());
        assertThat(json.path("type").asString()).isEqualTo("CONNECT");
        assertThat(json.path("data").path("username").asString()).isEqualTo(USERNAME);
        verifyNoInteractions(listener);
    }

    @Test
    void failedSendIsReported() throws IOException {
        establishConnection();
        doThrow(new IOException("Broken pipe")).when(session).sendMessage(any());

        receive(SERVER_INFO_JSON);

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void connectAckIsPassedToListener() {
        establishConnection();
        ConnectAck.ConnectAckData playerData = new ConnectAck.ConnectAckData(
                "player-1", USERNAME, PlayerColor.values()[0], true, "token-123");

        receive(objectMapper.writeValueAsString(new ConnectAck(playerData)));

        verify(listener).onConnectAck(playerData);
        verifyNoMoreInteractions(listener);
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void gameErrorIsPassedToListener(ErrorCode errorCode) {
        establishConnection();

        receive(errorJson(errorCode.getCode()));

        verify(listener).onError(errorCode.getCode());
        verify(listener, never()).onConnectAck(any());
    }

    @Test
    void unknownErrorCodeIsReportedAsGeneralError() {
        establishConnection();

        receive(errorJson("DOES_NOT_EXIST"));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void unknownMessageTypeIsIgnored() throws IOException {
        establishConnection();

        receive("""
                {"type": "DOES_NOT_EXIST", "data": {}}
                """);

        verifyNoInteractions(listener);
        verify(session, never()).sendMessage(any());
    }

    @Test
    void invalidJsonIsReported() {
        establishConnection();

        receive("this is not json");

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    @Test
    void transportErrorIsReported() {
        establishConnection();

        service.handleTransportError(session, new IOException("Connection reset"));

        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    // ---------------------- lobby state ----------------------

    @Test
    void lobbyStateIsStoredAndPassedToListeners() {
        establishConnection();
        List<LobbyState.LobbyStateData> received = new ArrayList<>();
        service.addLobbyStateListener(received::add);
        LobbyState.LobbyStateData state = lobbyState(true);

        receiveLobbyState(state);

        assertThat(received).containsExactly(state);
        assertThat(service.getCurrentLobbyState()).isEqualTo(state);
        verifyNoInteractions(listener);
    }

    @Test
    void removedLobbyStateListenerIsNotCalled() {
        establishConnection();
        List<LobbyState.LobbyStateData> received = new ArrayList<>();
        Registration registration = service.addLobbyStateListener(received::add);

        registration.remove();
        receiveLobbyState(lobbyState(true));

        assertThat(received).isEmpty();
    }

    // ---------------------- lobby settings ----------------------

    @Test
    void lobbySettingsAreStoredAndPassedToListeners() {
        establishConnection();
        List<LobbySettings.LobbySettingsData> received = new ArrayList<>();
        service.addLobbySettingsListener(received::add);

        receive(LOBBY_SETTINGS_JSON);

        assertThat(received).hasSize(1);
        assertThat(received.getFirst().getSettings()).isEqualTo(gameSettings());
        assertThat(service.getCurrentLobbySettings()).isEqualTo(received.getFirst());
        verifyNoInteractions(listener);
    }

    @Test
    void lobbySettingsLimitMayHaveNoMaximum() {
        establishConnection();

        receive(LOBBY_SETTINGS_JSON);

        var limits = service.getCurrentLobbySettings().getLimits();
        assertThat(limits.get("maxPlayers").getMaximum()).isEqualTo(4);
        assertThat(limits.get("gameDurationInSeconds").getMinimum()).isZero();
        assertThat(limits.get("gameDurationInSeconds").getMaximum()).isNull();
    }

    @Test
    void removedLobbySettingsListenerIsNotCalled() {
        establishConnection();
        List<LobbySettings.LobbySettingsData> received = new ArrayList<>();
        Registration registration = service.addLobbySettingsListener(received::add);

        registration.remove();
        receive(LOBBY_SETTINGS_JSON);

        assertThat(received).isEmpty();
    }

    @Test
    void connectDiscardsPreviousLobbyData() {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        receive(LOBBY_SETTINGS_JSON);

        establishConnection();

        assertThat(service.getCurrentLobbyState()).isNull();
        assertThat(service.getCurrentLobbySettings()).isNull();
    }

    // ---------------------- start game ----------------------

    @Test
    void startGameSendsOnlyTheSettingsFirst() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));

        service.startGame(gameSettings());

        List<JsonNode> sent = sentMessages(1);
        assertThat(sent.getFirst().path("type").asString()).isEqualTo("UPDATE_LOBBY_SETTINGS");
        JsonNode settings = sent.getFirst().path("data").path("settings");
        assertThat(objectMapper.treeToValue(settings, GameSettings.class)).isEqualTo(gameSettings());
    }

    @Test
    void confirmedSettingsStartTheGame() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(LOBBY_SETTINGS_JSON);

        JsonNode startGame = sentMessages(2).getLast();
        assertThat(startGame.path("type").asString()).isEqualTo("START_GAME");
        assertThat(startGame.path("data").isObject()).isTrue();
        assertThat(startGame.path("data").isEmpty()).isTrue();
        verifyNoInteractions(listener);
    }

    @Test
    void gameIsStartedOnlyOncePerRequest() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(LOBBY_SETTINGS_JSON);
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(2)).containsExactly("UPDATE_LOBBY_SETTINGS", "START_GAME");
    }

    @Test
    void lobbySettingsWithoutStartRequestDoNotStartTheGame() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));

        receive(LOBBY_SETTINGS_JSON);

        verify(session, never()).sendMessage(any());
    }

    @Test
    void gameIsNotStartedIfLobbyCanNoLongerStart() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receiveLobbyState(lobbyState(false));
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(1)).containsExactly("UPDATE_LOBBY_SETTINGS");
    }

    @Test
    void errorCancelsTheRequestedStart() throws IOException {
        establishConnection();
        receiveLobbyState(lobbyState(true));
        service.startGame(gameSettings());

        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));
        receive(LOBBY_SETTINGS_JSON);

        assertThat(sentTypes(1)).containsExactly("UPDATE_LOBBY_SETTINGS");
    }

    // ---------------------- game started ----------------------

    @Test
    void gameStartedIsStoredAndPassedToListeners() {
        establishConnection();
        List<GameStarted.GameStartedData> received = new ArrayList<>();
        service.addGameStartedListener(received::add);

        receive(GAME_STARTED_JSON);

        assertThat(received).hasSize(1);
        assertThat(service.getCurrentGame()).isEqualTo(received.getFirst());
        verifyNoInteractions(listener);
    }

    @Test
    void removedGameStartedListenerIsNotCalled() {
        establishConnection();
        List<GameStarted.GameStartedData> received = new ArrayList<>();
        Registration registration = service.addGameStartedListener(received::add);

        registration.remove();
        receive(GAME_STARTED_JSON);

        assertThat(received).isEmpty();
    }

    @Test
    void gameStartedDiscardsStateOfPreviousGame() {
        establishConnection();
        receive(GAME_STATE_UPDATE_JSON);

        receive(GAME_STARTED_JSON);

        assertThat(service.getCurrentGameState()).isNull();
    }

    // ---------------------- game state ----------------------

    @Test
    void gameStateIsStoredAndPassedToListeners() {
        establishConnection();
        List<GameStateUpdate.GameStateUpdateData> received = new ArrayList<>();
        service.addGameStateListener(received::add);

        receive(GAME_STATE_UPDATE_JSON);

        assertThat(received).hasSize(1);
        assertThat(service.getCurrentGameState()).isEqualTo(received.getFirst());
        verifyNoInteractions(listener);
    }

    @Test
    void removedGameStateListenerIsNotCalled() {
        establishConnection();
        List<GameStateUpdate.GameStateUpdateData> received = new ArrayList<>();
        Registration registration = service.addGameStateListener(received::add);

        registration.remove();
        receive(GAME_STATE_UPDATE_JSON);

        assertThat(received).isEmpty();
    }

    @Test
    void treasureMayHaveNoName() {
        establishConnection();

        receive(GAME_STATE_UPDATE_JSON);

        var tile = service.getCurrentGameState().getBoard().getTiles().getFirst().getFirst();
        assertThat(tile.getTreasure().getId()).isEqualTo(4);
        verifyNoInteractions(listener);
    }

    @Test
    void connectDiscardsPreviousGameData() {
        establishConnection();
        receive(GAME_STARTED_JSON);
        receive(GAME_STATE_UPDATE_JSON);

        establishConnection();

        assertThat(service.getCurrentGame()).isNull();
        assertThat(service.getCurrentGameState()).isNull();
    }

    // ---------------------- error listeners ----------------------

    @Test
    void errorIsPassedToErrorListenerInsteadOfConnectionListener() {
        establishConnection();
        List<String> received = new ArrayList<>();
        service.addErrorListener(received::add);

        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));

        assertThat(received).containsExactly(ErrorCode.GENERAL_ERROR.getCode());
        verifyNoInteractions(listener);
    }

    @Test
    void errorIsPassedToConnectionListenerAfterErrorListenerIsRemoved() {
        establishConnection();
        List<String> received = new ArrayList<>();
        Registration registration = service.addErrorListener(received::add);

        registration.remove();
        receive(errorJson(ErrorCode.GENERAL_ERROR.getCode()));

        assertThat(received).isEmpty();
        verify(listener).onError(ErrorCode.GENERAL_ERROR.getCode());
    }

    // ---------------------- turn actions ----------------------

    @Test
    void pushTileSendsPositionDirectionAndRotation() throws IOException {
        establishConnection();

        service.pushTile(new Coordinates(1, 0), Direction.RIGHT, Rotation.ROTATION_90);

        JsonNode json = sentMessages(1).getFirst();
        assertThat(json.path("type").asString()).isEqualTo("PUSH_TILE");
        assertThat(json.path("data").path("rowIndex").asInt()).isEqualTo(1);
        assertThat(json.path("data").path("columnIndex").asInt()).isZero();
        assertThat(json.path("data").path("rotation").asInt()).isEqualTo(1);
        assertThat(json.path("data").path("direction").asString()).isEqualTo("RIGHT");
    }

    @Test
    void moveFigureSendsTarget() throws IOException {
        establishConnection();

        service.moveFigure(new Coordinates(3, 4));

        JsonNode json = sentMessages(1).getFirst();
        assertThat(json.path("type").asString()).isEqualTo("MOVE_FIGURE");
        JsonNode target = json.path("data").path("targetCoordinates");
        assertThat(target.path("row").asInt()).isEqualTo(3);
        assertThat(target.path("column").asInt()).isEqualTo(4);
    }

    @Test
    void passMoveSendsEmptyData() throws IOException {
        establishConnection();

        service.passMove();

        JsonNode json = sentMessages(1).getFirst();
        assertThat(json.path("type").asString()).isEqualTo("PASS_MOVE");
        assertThat(json.path("data").isObject()).isTrue();
        assertThat(json.path("data").isEmpty()).isTrue();
    }

    // ---------------------- command error listeners ----------------------

    @Test
    void rejectedCommandIsPassedOnlyToCommandErrorListener() {
        establishConnection();
        List<GameError.ErrorData> commandErrors = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        service.addCommandErrorListener(commandErrors::add);
        service.addErrorListener(errors::add);

        receive(errorJson(ErrorCode.NOT_YOUR_TURN.getCode()));

        assertThat(commandErrors).hasSize(1);
        assertThat(commandErrors.getFirst().getErrorCode()).isEqualTo(ErrorCode.NOT_YOUR_TURN);
        assertThat(commandErrors.getFirst().getCorrelationType()).isEqualTo("CONNECT");
        assertThat(errors).isEmpty();
        verifyNoInteractions(listener);
    }

    @Test
    void removedCommandErrorListenerIsNotCalled() {
        establishConnection();
        List<GameError.ErrorData> received = new ArrayList<>();
        Registration registration = service.addCommandErrorListener(received::add);

        registration.remove();
        receive(errorJson(ErrorCode.NOT_YOUR_TURN.getCode()));

        assertThat(received).isEmpty();
        verify(listener).onError(ErrorCode.NOT_YOUR_TURN.getCode());
    }

    // ---------------------- private helper methods ----------------------

    private void establishConnection() {
        connect(CompletableFuture.completedFuture(session));
        service.afterConnectionEstablished(session);
    }

    private URI connect(CompletableFuture<WebSocketSession> result) {
        try (MockedConstruction<StandardWebSocketClient> clients = mockConstruction(
                StandardWebSocketClient.class,
                (client, _) -> when(client.execute(
                        any(WebSocketHandler.class), any(WebSocketHttpHeaders.class), any(URI.class)))
                        .thenReturn(result))) {

            service.connect("localhost", "8080", USERNAME, listener);

            ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
            verify(clients.constructed().getFirst())
                    .execute(eq(service), any(WebSocketHttpHeaders.class), uri.capture());
            return uri.getValue();
        }
    }

    private void receive(String json) {
        service.handleTextMessage(session, new TextMessage(json));
    }

    private void receiveLobbyState(LobbyState.LobbyStateData state) {
        receive(objectMapper.writeValueAsString(new LobbyState(state)));
    }

    private List<JsonNode> sentMessages(int expectedCount) throws IOException {
        ArgumentCaptor<TextMessage> sent = ArgumentCaptor.forClass(TextMessage.class);
        verify(session, times(expectedCount)).sendMessage(sent.capture());
        return sent.getAllValues().stream()
                .map(message -> objectMapper.readTree(message.getPayload()))
                .toList();
    }

    private List<String> sentTypes(int expectedCount) throws IOException {
        return sentMessages(expectedCount).stream()
                .map(json -> json.path("type").asString())
                .toList();
    }

    private static LobbyState.LobbyStateData lobbyState(boolean canStart) {
        LobbyState.LobbyStateData.Player player = new LobbyState.LobbyStateData.Player(
                "player-1", USERNAME, PlayerColor.values()[0], true, false, true);
        return new LobbyState.LobbyStateData(List.of(player), canStart);
    }

    // same values as "settings" in LOBBY_SETTINGS_JSON
    private static GameSettings gameSettings() {
        return new GameSettings(new GameSettings.BoardSize(7, 9), 3, 6, 1800, 30, 5);
    }

    private static String errorJson(String errorCode) {
        return """
                {
                  "type": "ERROR",
                  "data": {
                    "errorCode": "%s",
                    "message": "Test message",
                    "correlationType": "CONNECT"
                  }
                }
                """.formatted(errorCode);
    }
}
