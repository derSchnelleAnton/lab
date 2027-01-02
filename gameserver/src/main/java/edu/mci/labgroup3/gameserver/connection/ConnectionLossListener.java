package edu.mci.labgroup3.gameserver.connection;

/**
 * Is told when a connection is gone, whatever the reason.
 *
 * <p>Implements SA-01 and SA-02.
 */
public interface ConnectionLossListener {

    /**
     * Reacts to a lost connection. Called once per connection, after it was closed, while the caller holds the
     * state lock.
     *
     * @param connection the lost connection, which may never have logged in
     */
    void onConnectionLost(ClientConnection connection);
}
