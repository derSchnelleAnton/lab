package edu.mci.labgroup3.player_client.views;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.player_client.service.PlayerClientWebsocketConnectionService;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.views.layouts.MainLayout;

/**
 * View to enable users to login (FA-05) and to connect to a gameserver (FA-06).
 * Uses CONNECT to start a connection via a websocket to a gameserver (SCH-C-01).
 * Validates the username in the UI (SA-05).
 * Saves the identifier token for the reconnect (SA-02).
 */
@Route(value = "login", layout = MainLayout.class)
public class UserLoginView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {
    private final int NAME_MAX_LENGTH = 20;

    private final ClientSession clientSession;
    private final PlayerClientWebsocketConnectionService websocketConnectionService;

    private final TextField nameTextField = new TextField(getTranslation("user-login-view.text-field.name"));
    private final Button confirmNameButton = new Button(getTranslation("user-login-view.button.confirm"));
    private final HorizontalLayout inputLayout = new HorizontalLayout(nameTextField, confirmNameButton);
    private final Span errorLabel = new Span();

    public UserLoginView(ClientSession clientSession, PlayerClientWebsocketConnectionService websocketConnectionService) {
        this.clientSession = clientSession;
        this.websocketConnectionService = websocketConnectionService;

        add(new H2(getTranslation("user-login-view.headline")), inputLayout, errorLabel);
        configureInputLayout();
        configureNameTextField();
        configureErrorLabel();
        configureConfirmNameButton();
    }

    private void configureInputLayout() {
        inputLayout.setAlignItems(Alignment.BASELINE);
    }

    private void configureNameTextField() {
        nameTextField.setPlaceholder(getTranslation("user-login-view.text-field.name"));
        nameTextField.setClearButtonVisible(true);
        nameTextField.setMaxLength(NAME_MAX_LENGTH);
        nameTextField.setValueChangeMode(ValueChangeMode.LAZY);
        // no setMinLength / setErrorMessage: isValidName() and errorLabel handle that
    }

    private void configureErrorLabel() {
        errorLabel.setVisible(false);
        errorLabel.getStyle().set("color", "var(--lumo-error-text-color)");
        errorLabel.getStyle().set("font-size", "var(--lumo-font-size-s)");
        errorLabel.getElement().setAttribute("role", "alert");
    }

    private void configureConfirmNameButton() {
        confirmNameButton.setEnabled(false);
        confirmNameButton.addClickShortcut(Key.ENTER);
        confirmNameButton.addClickListener(_ -> connect());

        nameTextField.addValueChangeListener(event -> {
            String name = event.getValue();
            boolean valid = isValidName(name);

            if (!name.isBlank() && !valid) {
                showError(getTranslation("user-login-view.text-field.name.error.message"));
            } else {
                clearError(); // also removes old server errors as soon as the user types
            }
            confirmNameButton.setEnabled(valid);
        });
    }

    private void connect() {
        GetActiveServersResponse server = clientSession.getSelectedServer();
        String username = nameTextField.getValue().trim();
        UI ui = UI.getCurrent();

        confirmNameButton.setEnabled(false);
        clearError();

        websocketConnectionService.connect(server, username, new PlayerClientWebsocketConnectionService.ConnectionListener() {
            @Override
            public void onConnectAck(ConnectAck.ConnectAckData player) {
                ui.access(() -> {
                    clientSession.setPlayerData(player);
                    // ui.navigate(LobbyView.class);
                });
            }

            @Override
            public void onError(String code) {
                ui.access(() -> {
                    confirmNameButton.setEnabled(isValidName(nameTextField.getValue()));
                    showError(getTranslation("user-login-view.error." + code));
                });
            }
        });
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        nameTextField.setInvalid(true); // red border only, the text is in errorLabel
    }

    private void clearError() {
        errorLabel.setVisible(false);
        nameTextField.setInvalid(false);
    }

    private boolean isValidName(String name) {
        final int NAME_MIN_LENGTH = 3;
        int nameLength = name.trim().length();
        return nameLength >= NAME_MIN_LENGTH && nameLength <= NAME_MAX_LENGTH;
    }

    @Override
    public String getPageTitle() {
        return getTranslation("user-login-view.page-title");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (clientSession.getSelectedServer() == null) {
            event.forwardTo(ServerListView.class);
        }
    }
}