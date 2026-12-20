package edu.mci.labgroup3.player_client.views;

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
import edu.mci.labgroup3.player_client.views.layouts.MainLayout;

import java.util.List;

/**
 * View to list all available servers (FA-04).
 * Uses PlayerClientRestServices to get all available servers (SCH-V-02).
 **/
@Route(value = "", layout = MainLayout.class)
public class ServerListView extends VerticalLayout implements HasDynamicTitle {

    private final PlayerClientRestService playerClientRestService;
    private final ClientSession clientSession;

    private final Grid<GetActiveServersResponse> serverListGrid = new Grid<>(GetActiveServersResponse.class, false);
    private final Button confirmSelectionButton = new Button(getTranslation("server-list-view.button.confirm"));

    public ServerListView(PlayerClientRestService playerClientRestService, ClientSession clientSession) {
        this.playerClientRestService = playerClientRestService;
        this.clientSession = clientSession;

        add(new H2(getTranslation("server-list-view.headline")), serverListGrid, confirmSelectionButton);
        configureServerListGrid();
        configureSelectionButton();
        loadServers();
    }

    private void configureServerListGrid() {
        serverListGrid.addColumn(GetActiveServersResponse::name).setHeader(getTranslation("server-list-view.column.name"));
        serverListGrid.addColumn(server -> server.currentPlayers() + " / " + server.maxPlayers()).setHeader(getTranslation("server-list-view.column.players"));
        serverListGrid.addColumn(server -> toLabel(server.status())).setHeader(getTranslation("server-list-view.column.status"));
        serverListGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        serverListGrid.setEmptyStateText(getTranslation("server-list-view.empty"));
        serverListGrid.setAllRowsVisible(true);
        serverListGrid.addSelectionListener(event -> confirmSelectionButton.setEnabled(event.getFirstSelectedItem().isPresent()));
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

    private String toLabel(GameState status) {
        return switch (status) {
            case LOBBY -> getTranslation("status.lobby");
            case RUNNING -> getTranslation("status.running");
            case UNKNOWN -> getTranslation("status.unknown");
        };
    }

    @Override
    public String getPageTitle() {
        return getTranslation("server-list-view.page-title");
    }
}