package edu.mci.labgroup3.player_client;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.theme.aura.Aura;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;

@Push
@SpringBootApplication

@StyleSheet(value = Aura.STYLESHEET)
public class PlayerClientApplication implements AppShellConfigurator {

    static void main(String[] args) {
        SpringApplication.run(PlayerClientApplication.class, args);
    }

    public static void main(String[] args) {
        SpringApplication.run(PlayerClientApplication.class, args);
    }
}
