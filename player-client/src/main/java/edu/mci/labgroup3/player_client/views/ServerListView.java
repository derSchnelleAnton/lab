package edu.mci.labgroup3.player_client.views;

import java.util.List;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;

@Route("")
@PageTitle("Server auswählen")
public class ServerListView extends VerticalLayout {

    private final Grid<GetActiveServersResponse> serverGrid =
            new Grid<>(GetActiveServersResponse.class, false);
    private final Button selectButton = new Button("Spielserver auswählen");

    public ServerListView() {
        configureLayout();
        configureGrid();
        configureButton();

        add(new H2("Verfügbare Spielserver"), serverGrid, selectButton);
        loadServers();
    }

    private void configureLayout() {
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
    }

    private void configureGrid() {
        serverGrid.addColumn(GetActiveServersResponse::name).setHeader("Name");
        serverGrid.addColumn(server -> server.currentPlayers() + " / " + server.maxPlayers())
                .setHeader("Spieler");
        serverGrid.addColumn(server -> toLabel(server.status())).setHeader("Status");

        serverGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        serverGrid.setEmptyStateText("Keine Server verfügbar.");
        serverGrid.setAllRowsVisible(true);
        serverGrid.setWidth("60%");
        serverGrid.getStyle().set("margin", "0 auto");

        serverGrid.addSelectionListener(event ->
                selectButton.setEnabled(event.getFirstSelectedItem().isPresent()));
    }

    private void configureButton() {
        selectButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        selectButton.setEnabled(false);
        selectButton.addClickListener(event ->
                serverGrid.asSingleSelect().getOptionalValue().ifPresent(this::onServerSelected));
    }

    private void loadServers() {
        // TODO: replace with the REST client call for GET /api/servers
        serverGrid.setItems(List.of(
                new GetActiveServersResponse("s-1", "Gameserver Group 3", "localhost", 9000L, 4, 1, GameState.LOBBY),
                new GetActiveServersResponse("s-2", "Testserver", "localhost", 9001L, 4, 3, GameState.RUNNING)));
    }

    private void onServerSelected(GetActiveServersResponse server) {
        // TODO: open username dialog (FA-05)
    }

    private static String toLabel(GameState status) {
        return switch (status) {
            case LOBBY -> "Wartet auf Spieler";
            case RUNNING -> "Läuft";
            case UNKNOWN -> "Unbekannt";
        };
    }
}