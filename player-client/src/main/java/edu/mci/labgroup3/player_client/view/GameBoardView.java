package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.layout.MainLayout;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;

@Route(value = "game-board", layout = MainLayout.class)
public class GameBoardView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    public GameBoardView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;
    }

    @Override
    public String getPageTitle() {
        return getTranslation("game-board-view.page-title");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (clientSession.getPlayerData() == null) {
            event.forwardTo("");
            return;
        }

        GameStarted.GameStartedData game = websocketService.getCurrentGame();
        if (game == null) {
            event.forwardTo(LobbyView.class);
        }
    }
}
