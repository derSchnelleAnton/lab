package edu.mci.labgroup3.gameserver;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration of the game server with the prefix {@code gameserver}.
 *
 * <p>Implements SCH-C-01 and SCH-S-01.
 *
 * @param loginWindow time in which a new connection has to log in, 10 seconds if not configured
 * @param serverVersion version announced in {@code SERVER_INFO}
 * @param motd message of the day announced in {@code SERVER_INFO}
 * @throws IllegalArgumentException if the login window is not positive or a text is missing
 */
@ConfigurationProperties("gameserver")
public record GameServerProperties(Duration loginWindow, String serverVersion, String motd) {

    private static final Duration DEFAULT_LOGIN_WINDOW = Duration.ofSeconds(10);

    public GameServerProperties {
        if (loginWindow == null) {
            loginWindow = DEFAULT_LOGIN_WINDOW;
        }
        if (!loginWindow.isPositive()) {
            throw new IllegalArgumentException("gameserver.login-window must be positive: " + loginWindow);
        }
        if (serverVersion == null || motd == null) {
            throw new IllegalArgumentException("gameserver.server-version and gameserver.motd must be set");
        }
    }
}
