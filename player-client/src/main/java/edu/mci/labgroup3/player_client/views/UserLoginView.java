package edu.mci.labgroup3.player_client.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import edu.mci.labgroup3.player_client.views.layouts.MainLayout;

/**
 * View to enable users to login.
 */
@Route(value = "login", layout = MainLayout.class)
public class UserLoginView extends VerticalLayout implements HasDynamicTitle {
    private final int NAME_MIN_LENGTH = 3;
    private final int NAME_MAX_LENGTH = 20;

    private final TextField nameTextField = new TextField(getTranslation("user-login-view.text-field.name"));
    private final Button confirmNameButton = new Button(getTranslation("user-login-view.button.confirm"));
    private final HorizontalLayout inputLayout = new HorizontalLayout(nameTextField, confirmNameButton);

    public UserLoginView() {
        add(new H2(getTranslation("user-login-view.headline")), inputLayout);
        configureInputLayout();
        configureNameTextField();
        configureConfirmNameButton();
    }

    private void configureInputLayout() {
        inputLayout.setAlignItems(Alignment.END);
    }

    private void configureNameTextField() {
        nameTextField.setPlaceholder(getTranslation("user-login-view.text-field.name"));
        nameTextField.setClearButtonVisible(true);
        nameTextField.setMinLength(NAME_MIN_LENGTH);
        nameTextField.setMaxLength(NAME_MAX_LENGTH);
        nameTextField.setValueChangeMode(ValueChangeMode.EAGER);
    }

    private void configureConfirmNameButton() {
        confirmNameButton.setEnabled(false);

        nameTextField.addValueChangeListener(event -> {
            String name = event.getValue();

            confirmNameButton.setEnabled(
                    name != null &&
                            name.trim().length() >= NAME_MIN_LENGTH &&
                            name.trim().length() <= NAME_MAX_LENGTH
            );
        });

    }

    @Override
    public String getPageTitle() {
        return getTranslation("user-login-view.page-title");
    }
}
