package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.shared.Registration;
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
    @DisplayName("stops listening for game states when leaving the page")
    void onDetach_removesListener() {
        Registration registration = mock(Registration.class);
        when(websocketService.addGameStateListener(any())).thenReturn(registration);
        attach(mock(UI.class));

        view.onDetach(mock(DetachEvent.class));

        verify(registration).remove();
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
}