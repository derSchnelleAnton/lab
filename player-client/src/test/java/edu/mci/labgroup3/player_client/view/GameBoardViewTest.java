package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.board.*;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameBoardViewTest {

    private static final String ALICE_ID = "p-101";

    private static final String TILE_JSON = """
            {"entrances": ["UP", "RIGHT"], "rotation": 0, "treasure": null, "bonus": null, "isFixed": false}
            """;

    private static final String GAME_STATE_UPDATE_JSON = """
            {
              "type": "GAME_STATE_UPDATE",
              "data": {
                "board": {
                  "rows": 3,
                  "cols": 3,
                  "tiles": [
                    [%1$s, %1$s, %1$s],
                    [%1$s, %1$s, %1$s],
                    [%1$s, %1$s, %1$s]
                  ],
                  "spareTile": %1$s
                },
                "players": [
                  {
                    "playerId": "p-101",
                    "username": "Alice",
                    "playerColor": "RED",
                    "currentPosition": {"row": 0, "column": 0},
                    "homePosition": {"row": 0, "column": 0},
                    "remainingTreasureCount": 6,
                    "availableBonuses": [],
                    "isConnected": true,
                    "hasLeft": false,
                    "isAiControlled": false
                  },
                  {
                    "playerId": "p-102",
                    "username": "Bob",
                    "playerColor": "BLUE",
                    "currentPosition": {"row": 2, "column": 2},
                    "homePosition": {"row": 2, "column": 2},
                    "remainingTreasureCount": 6,
                    "availableBonuses": [],
                    "isConnected": true,
                    "hasLeft": false,
                    "isAiControlled": false
                  }
                ],
                "currentTurnInfo": {
                  "activePlayerId": "p-101",
                  "turnState": "WAITING_FOR_PUSH",
                  "turnEndTime": "2026-12-24T12:01:00Z",
                  "reachablePositions": [],
                  "activeBonus": null,
                  "remainingPushes": 1
                }
              }
            }
            """.formatted(TILE_JSON);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ClientSession clientSession;
    @Mock
    private PlayerClientWebsocketService websocketService;

    private GameBoardView view;

    @BeforeEach
    void setUp() {
        view = new GameBoardView(clientSession, websocketService);
    }

    // ---------- Navigation ----------

    @Test
    @DisplayName("forwards to the login if the player is not logged in")
    void beforeEnter_withoutPlayer_forwardsToLogin() {
        when(clientSession.getPlayerData()).thenReturn(null);
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);

        view.beforeEnter(event);

        verify(event).forwardTo("");
    }

    @Test
    @DisplayName("forwards to the lobby if no game has been started")
    void beforeEnter_withoutGame_forwardsToLobby() {
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);

        view.beforeEnter(event);

        verify(event).forwardTo(LobbyView.class);
    }

    @Test
    @DisplayName("stays on the page if a game is running")
    void beforeEnter_withRunningGame_doesNotForward() {
        when(websocketService.getCurrentGame()).thenReturn(mock(GameStarted.GameStartedData.class));
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);

        view.beforeEnter(event);

        verifyNoInteractions(event);
    }

    // ---------- Game board ----------

    @Test
    @DisplayName("shows no board before the first game state")
    void onAttach_withoutGameState_showsNoBoard() {
        attach(mock(UI.class));

        assertThat(find(GameBoardComponent.class, TileComponent.class)).isEmpty();
        assertThat(turnStatus().isVisible()).isFalse();
    }

    @Test
    @DisplayName("shows all tiles and pawns of an existing game state")
    void onAttach_withGameState_showsTilesAndPawns() {
        givenGameState(ALICE_ID);

        attach(mock(UI.class));

        assertThat(find(GameBoardComponent.class, TileComponent.class)).hasSize(9);
        assertThat(find(GameBoardComponent.class, PawnComponent.class)).hasSize(2);
        assertThat(find(PlayerLegendComponent.class, PawnComponent.class)).hasSize(2);
    }

    @Test
    @DisplayName("shows the board as soon as a game state arrives")
    void gameStateListener_newGameState_showsBoard() {
        UI ui = mock(UI.class);
        when(ui.access(any(Command.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Command.class).execute();
            return null;
        });
        attach(ui);
        ArgumentCaptor<Consumer<GameStateUpdate.GameStateUpdateData>> listener = ArgumentCaptor.captor();
        verify(websocketService).addGameStateListener(listener.capture());
        GameStateUpdate.GameStateUpdateData state = givenGameState(ALICE_ID);

        listener.getValue().accept(state);

        assertThat(find(GameBoardComponent.class, TileComponent.class)).hasSize(9);
        assertThat(turnStatus().isVisible()).isTrue();
    }

    @ParameterizedTest(name = "own player {0}: highlighted = {1}")
    @CsvSource({"p-101, true", "p-102, false"})
    @DisplayName("highlights the turn status only if it is the own turn")
    void onAttach_withGameState_highlightsOwnTurn(String ownPlayerId, boolean highlighted) {
        givenGameState(ownPlayerId);

        attach(mock(UI.class));

        assertThat(turnStatus().hasClassName("lab-status--own")).isEqualTo(highlighted);
    }

    @Test
    @DisplayName("stops listening when leaving the page")
    void onDetach_removesAllListeners() {
        Registration registration = mock(Registration.class);
        when(websocketService.addGameStateListener(any())).thenReturn(registration);
        when(websocketService.addCommandErrorListener(any())).thenReturn(registration);
        when(websocketService.addErrorListener(any())).thenReturn(registration);
        attach(mock(UI.class));

        view.onDetach(mock(DetachEvent.class));

        verify(registration, times(3)).remove();
    }

    // ---------- Turn actions ----------

    @ParameterizedTest(name = "{0}: visible = {1}")
    @CsvSource({
            "WAITING_FOR_BONUS_USE, true",
            "WAITING_FOR_PUSH,      false",
            "WAITING_FOR_MOVE,      true"})
    @DisplayName("shows the pass button only if passing is allowed")
    void passButton_dependsOnPhase(TurnState turnState, boolean visible) {
        givenGameState(ALICE_ID).getCurrentTurnInfo().setTurnState(turnState);

        attach(mock(UI.class));

        assertThat(passButton().isVisible()).isEqualTo(visible);
    }

    @Test
    @DisplayName("a click on the pass button passes")
    void clickOnPassButton_sendsPass() {
        givenGameState(ALICE_ID).getCurrentTurnInfo().setTurnState(TurnState.WAITING_FOR_MOVE);
        attach(mock(UI.class));

        click(passButton());

        verify(websocketService).passMove();
    }

    @Test
    @DisplayName("pushes the spare tile in its current rotation")
    void clickOnArrow_sendsPushWithRotation() {
        givenGameState(ALICE_ID);
        attach(mock(UI.class));

        click(find(SpareTileComponent.class, Button.class).getFirst());
        find(GameBoardComponent.class, Button.class).forEach(GameBoardViewTest::click);

        verify(websocketService).pushTile(new Coordinates(1, 0), Direction.RIGHT, Rotation.ROTATION_90);
    }

    @Test
    @DisplayName("moves the figure to the clicked field")
    void clickOnReachableField_sendsMove() {
        Coordinates target = new Coordinates(0, 1);
        GameStateUpdate.GameStateUpdateData.CurrentTurnInfo turn = givenGameState(ALICE_ID).getCurrentTurnInfo();
        turn.setTurnState(TurnState.WAITING_FOR_MOVE);
        turn.setReachablePositions(List.of(target));
        attach(mock(UI.class));

        click(find(GameBoardComponent.class, NativeButton.class).getFirst());

        verify(websocketService).moveFigure(target);
    }

    // ---------- Error messages ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "NOT_YOUR_TURN", "INVALID_TURN_PHASE", "INVALID_PUSH", "TARGET_UNREACHABLE",
            "POSITION_OCCUPIED", "REVERSING_PATH_FORBIDDEN", "GENERAL_ERROR"})
    @DisplayName("a known error code maps to its own message key")
    void toErrorMessageKey_knownCode_returnsKeyOfCode(String code) {
        String key = GameBoardView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("game-board-view.error." + code);
    }

    @ParameterizedTest(name = "{0}")
    @NullSource
    @ValueSource(strings = {"LOBBY_FULL", "DOES_NOT_EXIST"})
    @DisplayName("any other error code maps to the generic message key")
    void toErrorMessageKey_otherCode_returnsGenericKey(String code) {
        String key = GameBoardView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("game-board-view.error.GENERAL_ERROR");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"PUSH_TILE", "MOVE_FIGURE", "PASS_MOVE"})
    @DisplayName("a known correlation type maps to the message key of its action")
    void toActionMessageKey_knownType_returnsKeyOfAction(String correlationType) {
        String key = GameBoardView.toActionMessageKey(correlationType);

        assertThat(key).isEqualTo("game-board-view.error.action." + correlationType);
    }

    @ParameterizedTest(name = "{0}")
    @NullSource
    @ValueSource(strings = {"CONNECT", "DOES_NOT_EXIST"})
    @DisplayName("any other correlation type maps to the generic action")
    void toActionMessageKey_otherType_returnsGenericKey(String correlationType) {
        String key = GameBoardView.toActionMessageKey(correlationType);

        assertThat(key).isEqualTo("game-board-view.error.action.OTHER");
    }

    // ---------- private helper methods ----------

    private GameStateUpdate.GameStateUpdateData givenGameState(String ownPlayerId) {
        GameStateUpdate.GameStateUpdateData state = JsonMapper.builder().build()
                .readValue(GAME_STATE_UPDATE_JSON, GameStateUpdate.class).getData();
        when(websocketService.getCurrentGameState()).thenReturn(state);
        when(clientSession.getPlayerData().getPlayerId()).thenReturn(ownPlayerId);
        return state;
    }

    private void attach(UI ui) {
        AttachEvent event = mock(AttachEvent.class);
        when(event.getUI()).thenReturn(ui);
        view.onAttach(event);
    }

    private TurnStatusComponent turnStatus() {
        return descendants(view, TurnStatusComponent.class).getFirst();
    }

    private <T extends Component> List<T> find(Class<? extends Component> parent, Class<T> type) {
        return descendants(descendants(view, parent).getFirst(), type);
    }

    private static <T extends Component> List<T> descendants(Component root, Class<T> type) {
        return descendants(root).filter(type::isInstance).map(type::cast).toList();
    }

    private static Stream<Component> descendants(Component root) {
        return root.getChildren().flatMap(child -> Stream.concat(Stream.of(child), descendants(child)));
    }

    private Button passButton() {
        return descendants(view, Button.class).stream()
                .filter(button -> button.hasClassName("lab-pass"))
                .findFirst().orElseThrow();
    }

    private static void click(Component component) {
        ComponentUtil.fireEvent(component, new ClickEvent<>(component));
    }
}