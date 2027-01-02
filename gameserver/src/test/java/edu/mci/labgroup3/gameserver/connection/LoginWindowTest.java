package edu.mci.labgroup3.gameserver.connection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.CloseStatus;

import edu.mci.labgroup3.gameserver.GameServerProperties;

class LoginWindowTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");

    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final ClientConnection connection = mock(ClientConnection.class);
    private final LoginWindow loginWindow = new LoginWindow(
            scheduler,
            Clock.fixed(NOW, ZoneOffset.UTC),
            new GameServerProperties(Duration.ofSeconds(10), "1.0", "Hello"),
            new StateLock());

    @BeforeEach
    void openConnectionWithoutLogin() {
        doReturn(mock(ScheduledFuture.class)).when(scheduler).schedule(any(Runnable.class), any(Instant.class));
        when(connection.getId()).thenReturn("session-1");
        when(connection.getPlayerId()).thenReturn(Optional.empty());
        when(connection.isOpen()).thenReturn(true);
    }

    @Test
    @DisplayName("SCH-C-01: the login window ends exactly 10 seconds after connecting")
    void schedulesExpiryAfterConfiguredDuration() {
        loginWindow.start(connection);

        ArgumentCaptor<Instant> expiry = ArgumentCaptor.forClass(Instant.class);
        verify(scheduler).schedule(any(Runnable.class), expiry.capture());
        assertThat(expiry.getValue()).isEqualTo(Instant.parse("2027-01-02T12:00:10Z"));
    }

    @Test
    @DisplayName("SCH-C-01: a connection without a login is closed when the window ends")
    void closesConnectionWithoutLogin() {
        loginWindow.start(connection);

        scheduledExpiry().run();

        verify(connection).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("SCH-C-01: a login just before the end of the window keeps the connection open")
    void keepsConnectionThatJustLoggedIn() {
        loginWindow.start(connection);
        when(connection.getPlayerId()).thenReturn(Optional.of("p-101"));

        scheduledExpiry().run();

        verify(connection, never()).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("SCH-C-01: a cancelled window does not close the connection")
    void keepsConnectionAfterCancel() {
        loginWindow.start(connection);
        loginWindow.cancel(connection);

        scheduledExpiry().run();

        verify(connection, never()).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("SA-01: cancelling a window that was never started has no effect")
    void ignoresCancelWithoutStart() {
        loginWindow.cancel(connection);

        verify(connection, never()).close(any(CloseStatus.class));
    }

    private Runnable scheduledExpiry() {
        ArgumentCaptor<Runnable> expiry = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).schedule(expiry.capture(), any(Instant.class));
        return expiry.getValue();
    }
}
