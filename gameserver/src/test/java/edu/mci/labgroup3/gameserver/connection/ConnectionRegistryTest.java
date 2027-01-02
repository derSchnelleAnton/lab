package edu.mci.labgroup3.gameserver.connection;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.gameserver.test_support.RecordingWebSocketSession;

class ConnectionRegistryTest {

    private final ConnectionRegistry registry = new ConnectionRegistry();

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 4, 5})
    @DisplayName("SCH-S-01: the registry holds every open connection, also more than four")
    void holdsAllConnections(int count) {
        List<ClientConnection> connections = IntStream.range(0, count)
                .mapToObj(i -> connection("session-" + i))
                .toList();

        connections.forEach(registry::add);

        assertThat(registry.findAll()).containsExactlyInAnyOrderElementsOf(connections);
    }

    @Test
    @DisplayName("SCH-S-01: a connection is found by its session id")
    void findsConnectionById() {
        ClientConnection connection = connection("session-1");
        registry.add(connection);
        registry.add(connection("session-2"));

        assertThat(registry.findById("session-1")).containsSame(connection);
    }

    @Test
    @DisplayName("SCH-S-01: an unknown id gives an empty result")
    void returnsEmptyForUnknownId() {
        assertThat(registry.findById("unknown")).isEmpty();
    }

    @Test
    @DisplayName("SA-01: removing a connection twice has no effect the second time")
    void removesConnectionOnce() {
        ClientConnection connection = connection("session-1");
        registry.add(connection);

        assertThat(registry.remove("session-1")).containsSame(connection);
        assertThat(registry.remove("session-1")).isEmpty();
        assertThat(registry.findAll()).isEmpty();
    }

    private static ClientConnection connection(String id) {
        return new ClientConnection(new RecordingWebSocketSession().create(id));
    }
}
