package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.board.BoardModel;
import edu.mci.labgroup3.player_client.view.board.GameBoardComponent;
import edu.mci.labgroup3.player_client.view.board.GameStateMapper;
import edu.mci.labgroup3.player_client.view.board.InsertPosition;
import edu.mci.labgroup3.player_client.view.board.PlayerLegendComponent;
import edu.mci.labgroup3.player_client.view.board.SpareTileComponent;
import edu.mci.labgroup3.player_client.view.board.TurnStatusComponent;
import edu.mci.labgroup3.player_client.view.layout.MainLayout;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Route(value = "game", layout = MainLayout.class)
public class GameBoardView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private static final String ERROR_KEY_PREFIX = "game-board-view.error.";
    private static final String GENERAL_ERROR = "GENERAL_ERROR";
    private static final Set<String> KNOWN_ERROR_CODES = Set.of(
            "NOT_YOUR_TURN", "INVALID_TURN_PHASE", "INVALID_PUSH", "TARGET_UNREACHABLE",
            "POSITION_OCCUPIED", "REVERSING_PATH_FORBIDDEN", GENERAL_ERROR);
    private static final String OTHER_ACTION = "OTHER";
    private static final Set<String> KNOWN_ACTIONS = Set.of("PUSH_TILE", "MOVE_FIGURE", "PASS_MOVE");
    private static final int ERROR_DURATION_IN_MS = 5_000;

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    private final TurnStatusComponent turnStatus = new TurnStatusComponent();
    private final Button passButton = new Button("", _ -> passMove());
    private final GameBoardComponent gameBoard = new GameBoardComponent(this::pushTile, this::moveFigure);
    private final SpareTileComponent spareTile = new SpareTileComponent();
    private final PlayerLegendComponent legend = new PlayerLegendComponent();
    private final Span waitingHint = new Span(getTranslation("game-board-view.waiting"));

    private final List<Registration> registrations = new ArrayList<>();

    public GameBoardView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;

        Div sidebar = new Div(
                new H3(getTranslation("game-board-view.spare-tile")), spareTile,
                new H3(getTranslation("game-board-view.players")), legend);
        sidebar.addClassName("lab-sidebar");

        Div content = new Div(gameBoard, sidebar);
        content.addClassName("lab-game");

        passButton.addClassName("lab-pass");
        Div turn = new Div(turnStatus, passButton);
        turn.addClassName("lab-turn");

        turnStatus.setVisible(false);
        passButton.setVisible(false);
        add(waitingHint, turn, content);
    }

    @Override
    public String getPageTitle() {
        return getTranslation("game-board-view.page-title");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (clientSession.getPlayerData() == null) {
            event.forwardTo("");
        } else if (websocketService.getCurrentGame() == null) {
            event.forwardTo(LobbyView.class); // noch kein Spiel gestartet
        }
    }

    @Override
    protected void onAttach(AttachEvent event) {
        UI ui = event.getUI();
        // refresh() liest immer den neuesten Stand, daher kann kein altes Update ein neueres überschreiben
        registrations.add(websocketService.addGameStateListener(_ -> ui.access(this::refresh)));
        registrations.add(websocketService.addCommandErrorListener(
                error -> ui.access(() -> showError(error.getErrorCode().getCode(), error.getCorrelationType()))));
        registrations.add(websocketService.addErrorListener(
                errorCode -> ui.access(() -> showError(errorCode, null))));
        refresh();
    }

    @Override
    protected void onDetach(DetachEvent event) {
        registrations.forEach(Registration::remove);
        registrations.clear();
    }

    private void pushTile(InsertPosition position) {
        websocketService.pushTile(position.position(), position.direction(), spareTile.getRotation());
    }

    private void moveFigure(Coordinates target) {
        websocketService.moveFigure(target);
    }

    private void passMove() {
        websocketService.passMove();
    }

    private void refresh() {
        GameStateUpdate.GameStateUpdateData state = websocketService.getCurrentGameState();
        if (state == null) {
            showStartedGame(websocketService.getCurrentGame());
            return;
        }

        BoardModel board = GameStateMapper.toBoardModel(state, clientSession.getPlayerData().getPlayerId());

        waitingHint.setVisible(false);
        turnStatus.setVisible(true);
        turnStatus.update(board);
        updatePassButton(board);
        gameBoard.update(board);
        legend.update(board.pawns());
        spareTile.update(board.spareTile(), board.canPush());
    }

    private void updatePassButton(BoardModel board) {
        passButton.setVisible(board.canPass());
        passButton.setText(getTranslation(board.turnState() == TurnState.WAITING_FOR_BONUS_USE
                ? "game-board-view.pass.bonus"
                : "game-board-view.pass.move"));
    }

    private void showError(String errorCode, String correlationType) {
        String message = getTranslation(toActionMessageKey(correlationType))
                + ": " + getTranslation(toErrorMessageKey(errorCode));
        Notification.show(message, ERROR_DURATION_IN_MS, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private void showStartedGame(GameStarted.GameStartedData game) {
        if (game != null) {
            spareTile.update(GameStateMapper.toTileModel(game.getSpareTile()), false);
        }
    }

    // ---------------------- static helper methods ----------------------

    static String toActionMessageKey(String correlationType) {
        boolean known = correlationType != null && KNOWN_ACTIONS.contains(correlationType);
        return ERROR_KEY_PREFIX + "action." + (known ? correlationType : OTHER_ACTION);
    }

    static String toErrorMessageKey(String errorCode) {
        boolean known = errorCode != null && KNOWN_ERROR_CODES.contains(errorCode);
        return ERROR_KEY_PREFIX + (known ? errorCode : GENERAL_ERROR);
    }
}