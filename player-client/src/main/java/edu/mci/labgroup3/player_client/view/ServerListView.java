package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.player_client.service.PlayerClientRestService;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.layouts.MainLayout;

import java.util.List;

/**
 * View to list all available servers (FA-04).
 * Uses PlayerClientRestService to get all available servers (SCH-V-02).
 * The selected server is stored in the ClientSession and the login view is opened (FA-05).
 */
@Route(value = "", layout = MainLayout.class)
public class ServerListView extends VerticalLayout implements HasDynamicTitle {

    private final PlayerClientRestService playerClientRestService;
    private final ClientSession clientSession;

    private final Grid<GetActiveServersResponse> serverListGrid = new Grid<>(GetActiveServersResponse.class, false);
    private final Button confirmSelectionButton = new Button(getTranslation("server-list-view.button.confirm"));

    /**
     * Creates the view and loads the list of servers.
     *
     * @param playerClientRestService service that asks the directory server for the active servers
     * @param clientSession           session that stores the selected server
     */
    public ServerListView(PlayerClientRestService playerClientRestService, ClientSession clientSession) {
        this.playerClientRestService = playerClientRestService;
        this.clientSession = clientSession;

        add(new H2(getTranslation("server-list-view.headline")), serverListGrid, confirmSelectionButton);
        configureServerListGrid();
        configureSelectionButton();
        loadServers();
    }

    @Override
    public String getPageTitle() {
        return getTranslation("server-list-view.page-title");
    }

    /**
     * Maps a server status to the key of its label.
     *
     * @param status the status reported by the directory server
     * @return the translation key of the label
     */
    public static String toStatusMessageKey(GameState status) {
        return switch (status) {
            case LOBBY -> "status.lobby";
            case RUNNING -> "status.running";
            case UNKNOWN -> "status.unknown";
        };
    }

    /**
     * Formats the utilisation of a server as "current / maximum" (FA-04).
     *
     * @param server the server from the directory server
     * @return text like "2 / 4"
     */
    public static String toPlayerCountLabel(GetActiveServersResponse server) {
        return server.currentPlayers() + " / " + server.maxPlayers();
    }

    private void configureServerListGrid() {
        serverListGrid.addColumn(GetActiveServersResponse::name)
                .setHeader(getTranslation("server-list-view.column.name"));
        serverListGrid.addColumn(ServerListView::toPlayerCountLabel)
                .setHeader(getTranslation("server-list-view.column.players"));
        serverListGrid.addColumn(server -> getTranslation(toStatusMessageKey(server.status())))
                .setHeader(getTranslation("server-list-view.column.status"));
        serverListGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        serverListGrid.setEmptyStateText(getTranslation("server-list-view.empty"));
        serverListGrid.setAllRowsVisible(true);
        serverListGrid.addSelectionListener(
                event -> confirmSelectionButton.setEnabled(event.getFirstSelectedItem().isPresent()));
    }

    private void configureSelectionButton() {
        confirmSelectionButton.setEnabled(false);
        confirmSelectionButton.addClickListener(_ -> {
            serverListGrid.asSingleSelect().getOptionalValue().ifPresent(clientSession::setSelectedServer);
            UI.getCurrent().navigate(UserLoginView.class);
        });
    }

    private void loadServers() {
        List<GetActiveServersResponse> servers = playerClientRestService.getActiveServers();
        serverListGrid.setItems(servers);
    }
}