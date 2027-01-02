package edu.mci.labgroup3.gameserver.connection;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;

import edu.mci.labgroup3.gameserver.GameServerProperties;

/**
 * Closes connections that do not log in within the configured time.
 *
 * <p>Implements SCH-C-01.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginWindow {

    private final TaskScheduler loginWindowScheduler;
    private final Clock gameServerClock;
    private final GameServerProperties properties;
    private final StateLock stateLock;
    /** Guarded by the state lock. */
    private final Map<String, PendingWindow> pendingWindows = new HashMap<>();

    /**
     * Starts the login window of a new connection.
     *
     * @param connection connection that has to log in
     */
    public void start(ClientConnection connection) {
        stateLock.execute(() -> {
            PendingWindow window = new PendingWindow();
            // Registered before scheduling, so that an immediately running task finds its window.
            pendingWindows.put(connection.getId(), window);
            Instant expiry = gameServerClock.instant().plus(properties.loginWindow());
            window.task = loginWindowScheduler.schedule(() -> expire(connection, window), expiry);
        });
    }

    /**
     * Ends the login window without closing the connection. Has no effect if no window is running.
     *
     * @param connection connection that logged in or was lost
     */
    public void cancel(ClientConnection connection) {
        stateLock.execute(() -> {
            PendingWindow window = pendingWindows.remove(connection.getId());
            if (window != null && window.task != null) {
                window.task.cancel(false);
            }
        });
    }

    private void expire(ClientConnection connection, PendingWindow window) {
        stateLock.execute(() -> {
            // A task that could not be cancelled in time finds its window removed.
            if (!pendingWindows.remove(connection.getId(), window)) {
                return;
            }
            if (connection.getPlayerId().isEmpty()) {
                log.info("Login window expired: connection={}", connection.getId());
                connection.close(CloseStatus.POLICY_VIOLATION);
            }
        });
    }

    private static final class PendingWindow {
        private ScheduledFuture<?> task;
    }
}
