package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.board.BoardModel;
import edu.mci.labgroup3.player_client.view.board.GameBoardComponent;
import edu.mci.labgroup3.player_client.view.board.GameStateMapper;
import edu.mci.labgroup3.player_client.view.board.PlayerLegendComponent;
import edu.mci.labgroup3.player_client.view.board.TileComponent;
import edu.mci.labgroup3.player_client.view.board.TileModel;
import edu.mci.labgroup3.player_client.view.board.TurnStatusComponent;
import edu.mci.labgroup3.player_client.view.layout.MainLayout;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;

import java.util.List;

@Route(value = "game", layout = MainLayout.class)
public class GameBoardView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    private final TurnStatusComponent turnStatus = new TurnStatusComponent();
    private final GameBoardComponent gameBoard = new GameBoardComponent();
    private final TileComponent spareTile = new TileComponent(getTranslation("game-board-view.spare-tile"));
    private final PlayerLegendComponent legend = new PlayerLegendComponent();
    private final Span waitingHint = new Span(getTranslation("game-board-view.waiting"));

    private Registration gameStateRegistration;

    public GameBoardView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;

        Div sidebar = new Div(
                new H3(getTranslation("game-board-view.spare-tile")), spareTile,
                new H3(getTranslation("game-board-view.players")), legend);
        sidebar.addClassName("lab-sidebar");

        Div content = new Div(gameBoard, sidebar);
        content.addClassName("lab-game");

        turnStatus.setVisible(false);
        add(waitingHint, turnStatus, content);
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
        gameStateRegistration = websocketService.addGameStateListener(_ -> ui.access(this::refresh));
        refresh();
    }

    @Override
    protected void onDetach(DetachEvent event) {
        if (gameStateRegistration != null) {
            gameStateRegistration.remove();
            gameStateRegistration = null;
        }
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
        gameBoard.update(board);
        legend.update(board.pawns());
        showSpareTile(board.spareTile());
    }

    private void showStartedGame(GameStarted.GameStartedData game) {
        if (game != null) {
            showSpareTile(GameStateMapper.toTileModel(game.getSpareTile()));
        }
    }

    private void showSpareTile(TileModel tile) {
        spareTile.setVisible(tile != null);
        if (tile != null) {
            spareTile.update(tile, List.of(), List.of(), false);
        }
    }
}