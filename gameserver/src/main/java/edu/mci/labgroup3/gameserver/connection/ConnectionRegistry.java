package edu.mci.labgroup3.gameserver.connection;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * All open connections of the game server. This class is thread-safe.
 *
 * <p>Implements SCH-S-01.
 */
@Component
public class ConnectionRegistry {

    private final Map<String, ClientConnection> connections = new ConcurrentHashMap<>();

    /**
     * Adds an open connection.
     *
     * @param connection new connection
     */
    public void add(ClientConnection connection) {
        connections.put(connection.getId(), connection);
    }

    /**
     * Looks up a connection.
     *
     * @param id id of the connection
     * @return the connection, empty if unknown
     */
    public Optional<ClientConnection> findById(String id) {
        return Optional.ofNullable(connections.get(id));
    }

    /**
     * Removes a connection.
     *
     * @param id id of the connection
     * @return the removed connection, empty if it was already removed
     */
    public Optional<ClientConnection> remove(String id) {
        return Optional.ofNullable(connections.remove(id));
    }

    /**
     * Returns all connections.
     *
     * @return snapshot of the open connections
     */
    public List<ClientConnection> findAll() {
        return List.copyOf(connections.values());
    }
}
