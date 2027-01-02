package edu.mci.labgroup3.gameserver.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import edu.mci.labgroup3.gameserver.test_support.WebSocketTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "gameserver.login-window=4s")
class LoginWindowIT {

    private static final Duration WINDOW = Duration.ofSeconds(4);
    private static final Duration HALF_WINDOW = Duration.ofSeconds(2);
    /** An invalid command after half the window would end a restarted window only after 6 seconds. */
    private static final Duration LATEST_CLOSE = Duration.ofMillis(5500);

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("SCH-C-01: a connection without a login is closed when the window ends")
    void closesConnectionWithoutLogin() throws Exception {
        Instant start = Instant.now();
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            client.awaitClose();

            assertThat(Duration.between(start, Instant.now())).isBetween(WINDOW, LATEST_CLOSE);
        }
    }

    @Test
    @DisplayName("SCH-C-01: an invalid command does not extend the login window")
    void invalidCommandDoesNotExtendWindow() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            Instant connected = Instant.now();
            Thread.sleep(HALF_WINDOW);
            assertThat(client.isOpen()).isTrue();
            client.send("{bad");

            client.awaitClose();

            assertThat(Duration.between(connected, Instant.now())).isLessThan(LATEST_CLOSE);
        }
    }
}
