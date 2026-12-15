package edu.mci.labgroup3.player_client.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.player_client.service.PlayerClientRestService;

import java.util.List;

/**
 * Basic view to list all available servers.
 **/
@Route("")
@PageTitle("Spielserver beitreten")
public class ServerListView extends VerticalLayout {

    private final PlayerClientRestService playerClientRestService;

    private final Grid<GetActiveServersResponse> serverListGrid = new Grid<>(GetActiveServersResponse.class, false);
    private final Button confirmSelectionButton = new Button("Auswahl bestätigen");

    public ServerListView(PlayerClientRestService playerClientRestService) {
        this.playerClientRestService = playerClientRestService;

        add(new H2("Wähle einen Spielserver aus, um einer Partie beizutreten:"), serverListGrid, confirmSelectionButton);
        configureServerListGrid();
        configureSelectionButton();
        loadServers();
    }

    private void configureServerListGrid() {
        serverListGrid.addColumn(GetActiveServersResponse::name).setHeader("Name");
        serverListGrid.addColumn(server -> server.currentPlayers() + " / " + server.maxPlayers()).setHeader("Spieler");
        serverListGrid.addColumn(server -> toLabel(server.status())).setHeader("Status");

        serverListGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        serverListGrid.setEmptyStateText("Derzeit gibt es keine verfügbaren Server.");
        serverListGrid.setAllRowsVisible(true);

        serverListGrid.addSelectionListener(event -> confirmSelectionButton.setEnabled(event.getFirstSelectedItem().isPresent()));
    }

    private void configureSelectionButton() {
        confirmSelectionButton.setEnabled(false);
        confirmSelectionButton.addClickListener(event -> serverListGrid.asSingleSelect().getOptionalValue().ifPresent(this::onConfirmServerSelection));
    }

    private void loadServers() {
        List<GetActiveServersResponse> servers = playerClientRestService.getActiveServers();
        serverListGrid.setItems(servers);
    }

    static String toLabel(GameState status) {
        return switch (status) {
            case LOBBY -> "Wartet auf Spieler";
            case RUNNING -> "Läuft";
            case UNKNOWN -> "Unbekannt";
        };
    }

    private void onConfirmServerSelection(GetActiveServersResponse server) {
        Notification.show("Der Server " + server.name() + " wurde ausgewählt.");
    }

}