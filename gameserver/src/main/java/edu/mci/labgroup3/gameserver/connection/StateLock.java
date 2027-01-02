package edu.mci.labgroup3.gameserver.connection;

import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Component;

/**
 * The single lock for everything that changes the state of the game server: commands, timers and connection loss.
 *
 * <p>Implements SA-01.
 */
@Component
public class StateLock {

    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Runs an action while no other state change is running.
     *
     * @param action state change to run
     */
    public void execute(Runnable action) {
        lock.lock();
        try {
            action.run();
        } finally {
            lock.unlock();
        }
    }
}
