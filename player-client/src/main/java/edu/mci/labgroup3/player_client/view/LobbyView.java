package edu.mci.labgroup3.player_client.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.form.LobbySettingsForm;
import edu.mci.labgroup3.player_client.view.layout.MainLayout;
import edu.mci.labgroup3.player_client.websocket.PlayerClientWebsocketService;

import java.util.ArrayList;
import java.util.List;

@Route(value = "lobby", layout = MainLayout.class)
public class LobbyView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    private final Grid<LobbyState.LobbyStateData.Player> playerListGrid = new Grid<>(LobbyState.LobbyStateData.Player.class, false);
    private final LobbySettingsForm settingsForm = new LobbySettingsForm();
    private final Button startButton = new Button();
    private final List<Registration> registrations = new ArrayList<>();

    public LobbyView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;

        configurePlayerListGrid();
        configureStartButton();

        add(new H2(getTranslation("lobby-view.headline")),
                playerListGrid,
                new H2(getTranslation("lobby-view.settings.headline")),
                settingsForm,
                startButton);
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

        registrations.add(websocketService.addLobbyStateListener(
                state -> ui.access(() -> showLobbyState(state))));
        registrations.add(websocketService.addLobbySettingsListener(
                settings -> ui.access(() -> settingsForm.showSettings(settings))));
        registrations.add(websocketService.addErrorListener(
                errorCode -> ui.access(() -> showError(errorCode))));

        LobbyState.LobbyStateData currentState = websocketService.getCurrentLobbyState();
        if (currentState != null) {
            showLobbyState(currentState);
        }

        LobbySettings.LobbySettingsData currentSettings = websocketService.getCurrentLobbySettings();
        if (currentSettings != null) {
            settingsForm.showSettings(currentSettings);
        }
    }

    @Override
    protected void onDetach(DetachEvent event) {
        registrations.forEach(Registration::remove);
        registrations.clear();
    }

    private void showLobbyState(LobbyState.LobbyStateData state) {
        playerListGrid.setItems(state.getPlayers());

        boolean admin = isCurrentPlayerAdmin(state);
        settingsForm.setEditable(admin);
        startButton.setEnabled(admin && state.getCanStart());
    }

    private boolean isCurrentPlayerAdmin(LobbyState.LobbyStateData state) {
        String ownPlayerId = clientSession.getPlayerData().getPlayerId();
        return state.getPlayers().stream()
                .anyMatch(player -> player.getPlayerId().equals(ownPlayerId) && player.getIsAdmin());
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

    private void configureStartButton() {
        startButton.setText(getTranslation("lobby-view.start-game"));
        startButton.setEnabled(false);
        startButton.addClickListener(_ -> {
            if (!settingsForm.isValid()) {
                Notification.show(getTranslation("lobby-view.settings.invalid"));
                return;
            }
            startButton.setEnabled(false);
            websocketService.startGame(settingsForm.getSettings());
        });
    }

    private void showError(String errorCode) {
        Notification.show(getTranslation("lobby-view.error." + errorCode));

        LobbyState.LobbyStateData state = websocketService.getCurrentLobbyState();
        if (state != null) {
            startButton.setEnabled(isCurrentPlayerAdmin(state) && state.getCanStart());
        }
    }
}

