package edu.mci.labgroup3.player_client.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.player_client.service.DirectoryServerException;
import edu.mci.labgroup3.player_client.service.PlayerClientRestService;

import java.util.List;

@Route("")
@PageTitle("Server auswählen")
public class ServerListView extends VerticalLayout {

    private final Grid<GetActiveServersResponse> serverGrid =
            new Grid<>(GetActiveServersResponse.class, false);
    private final Button selectButton = new Button("Spielserver auswählen");
    private final PlayerClientRestService playerClientRestService;

    public ServerListView(PlayerClientRestService playerClientRestService) {
        this.playerClientRestService = playerClientRestService;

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
        serverGrid.setWidth("50%");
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
        try {
            List<GetActiveServersResponse> servers = playerClientRestService.getActiveServers();
            serverGrid.setItems(servers);
        } catch (DirectoryServerException ex) {
            Notification.show("Die verfügbaren Server konnten nicht geladen werden: " + ex.getMessage());
        }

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