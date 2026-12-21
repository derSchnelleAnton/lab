package edu.mci.labgroup3.player_client.view;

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
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.player_client.service.PlayerClientWebsocketService;
import edu.mci.labgroup3.player_client.session.ClientSession;
import edu.mci.labgroup3.player_client.view.layouts.MainLayout;

import java.util.Set;

/**
 * View to enable users to login (FA-05) and to connect to a gameserver (FA-06).
 * Uses CONNECT to start a connection via a websocket to a gameserver (SCH-C-01).
 * Validates the username length in the UI (SA-05); the gameserver rejects duplicate names.
 * Saves the identifier token for the reconnect (SA-02).
 */
@Route(value = "login", layout = MainLayout.class)
public class UserLoginView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

    private static final int NAME_MIN_LENGTH = 3;
    private static final int NAME_MAX_LENGTH = 20;
    private static final String ERROR_MESSAGE_KEY_PREFIX = "user-login-view.error.";
    private static final String UNKNOWN_ERROR_MESSAGE_KEY = ERROR_MESSAGE_KEY_PREFIX + "UNKNOWN";
    private static final Set<String> KNOWN_ERROR_CODES = Set.of(
            ErrorCode.LOBBY_FULL.getCode(),
            ErrorCode.USERNAME_TAKEN.getCode(),
            ErrorCode.GAME_ALREADY_STARTED.getCode(),
            PlayerClientWebsocketService.ERROR_CONNECTION_FAILED,
            PlayerClientWebsocketService.ERROR_CONNECTION_CLOSED,
            PlayerClientWebsocketService.ERROR_CONNECT_TIMEOUT,
            PlayerClientWebsocketService.ERROR_SEND_FAILED,
            PlayerClientWebsocketService.ERROR_INVALID_MESSAGE);

    private final ClientSession clientSession;
    private final PlayerClientWebsocketService websocketService;

    private final TextField nameTextField = new TextField(getTranslation("user-login-view.text-field.name"));
    private final Button confirmNameButton = new Button(getTranslation("user-login-view.button.confirm"));
    private final HorizontalLayout inputLayout = new HorizontalLayout(nameTextField, confirmNameButton);
    private final Span errorLabel = new Span();

    /**
     * Creates the login view.
     *
     * @param clientSession    session that holds the selected server and the player data
     * @param websocketService service that connects to the gameserver
     */
    public UserLoginView(ClientSession clientSession, PlayerClientWebsocketService websocketService) {
        this.clientSession = clientSession;
        this.websocketService = websocketService;

        add(new H2(getTranslation("user-login-view.headline")), inputLayout, errorLabel);
        configureInputLayout();
        configureNameTextField();
        configureErrorLabel();
        configureConfirmNameButton();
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

    /**
     * Checks the length of a username without surrounding whitespace. Implements SA-05 on the client side.
     *
     * @param name the text of the input field
     * @return true if the name has 3 to 20 characters
     */
    static boolean isValidName(String name) {
        int nameLength = name.trim().length();
        return nameLength >= NAME_MIN_LENGTH && nameLength <= NAME_MAX_LENGTH;
    }

    /**
     * Maps an error code to the key of its message. Unknown codes get a generic message,
     * because the server may send error codes the login does not expect.
     *
     * @param code an ErrorCode of the server or an error code of the websocket service, may be null
     * @return the translation key of the message
     */
    static String toErrorMessageKey(String code) {
        if (code != null && KNOWN_ERROR_CODES.contains(code)) {
            return ERROR_MESSAGE_KEY_PREFIX + code;
        }
        return UNKNOWN_ERROR_MESSAGE_KEY;
    }

    private void configureInputLayout() {
        inputLayout.setAlignItems(Alignment.BASELINE);
    }

    private void configureNameTextField() {
        nameTextField.setPlaceholder(getTranslation("user-login-view.text-field.name"));
        nameTextField.setClearButtonVisible(true);
        nameTextField.setMaxLength(NAME_MAX_LENGTH);
        nameTextField.setValueChangeMode(ValueChangeMode.LAZY);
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
            boolean isValid = isValidName(name);

            if (!name.isBlank() && !isValid) {
                showError(getTranslation("user-login-view.text-field.name.error.message"));
            } else {
                clearError();
            }
            confirmNameButton.setEnabled(isValid);
        });
    }

    private void connect() {
        GetActiveServersResponse server = clientSession.getSelectedServer();
        String username = nameTextField.getValue().trim();
        UI ui = UI.getCurrent();

        confirmNameButton.setEnabled(false);
        clearError();

        websocketService.connect(server, username, new PlayerClientWebsocketService.ConnectionListener() {
            @Override
            public void onConnectAck(ConnectAck.ConnectAckData playerData) {
                ui.access(() -> {
                    clientSession.setPlayerData(playerData);
                    nameTextField.setReadOnly(true);
                });
            }

            @Override
            public void onError(String code) {
                ui.access(() -> {
                    confirmNameButton.setEnabled(isValidName(nameTextField.getValue()));
                    showError(getTranslation(toErrorMessageKey(code)));
                });
            }
        });
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        nameTextField.setInvalid(true);
    }

    private void clearError() {
        errorLabel.setVisible(false);
        nameTextField.setInvalid(false);
    }
}