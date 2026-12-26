package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.layout.MainLayout;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;

import java.util.List;

@Route(value = "lobby", layout = MainLayout.class)
public class LobbyView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    private final Grid<LobbyState.LobbyStateData.Player> playerListGrid = new Grid<>(LobbyState.LobbyStateData.Player.class, false);
    private Registration lobbyStateRegistration;

    public LobbyView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;

        add(new H2(getTranslation("lobby-view.headline")), playerListGrid);
        configurePlayerListGrid();
    }

    @Override
    public String getPageTitle() {
        return getTranslation("lobby-view.page-title");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (clientSession.getPlayerData() == null) {
            event.forwardTo("");
        }
    }

    @Override
    protected void onAttach(AttachEvent event) {
        UI ui = event.getUI();

        // Zuerst registrieren, dann den aktuellen Stand laden, damit kein Update verloren geht
        lobbyStateRegistration = websocketService.addLobbyStateListener(
                state -> ui.access(() -> updatePlayers(state.getPlayers())));

        LobbyState.LobbyStateData currentState = websocketService.getCurrentLobbyState();
        if (currentState != null) {
            updatePlayers(currentState.getPlayers());
        }
    }

    @Override
    protected void onDetach(DetachEvent event) {
        if (lobbyStateRegistration != null) {
            lobbyStateRegistration.remove();
            lobbyStateRegistration = null;
        }
    }

    private void updatePlayers(List<LobbyState.LobbyStateData.Player> players) {
        playerListGrid.setItems(players);
    }

    private void configurePlayerListGrid() {
        playerListGrid.addColumn(LobbyState.LobbyStateData.Player::getUsername)
                .setHeader(getTranslation("lobby-view.grid.username"));
        playerListGrid.addColumn(LobbyState.LobbyStateData.Player::getPlayerColor)
                .setHeader(getTranslation("lobby-view.grid.color"));
        playerListGrid.addColumn(player -> getTranslation(
                        player.getIsAdmin() ? "lobby-view.grid.admin" : "lobby-view.grid.player"))
                .setHeader(getTranslation("lobby-view.grid.role"));
        playerListGrid.setAllRowsVisible(true);
    }
}

