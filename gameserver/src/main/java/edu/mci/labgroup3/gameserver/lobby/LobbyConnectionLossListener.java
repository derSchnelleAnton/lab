package edu.mci.labgroup3.gameserver.lobby;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.ConnectionLossListener;

/**
 * Marks the lobby member of a lost connection as disconnected.
 *
 * <p>Implements SA-01 and SA-02.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LobbyConnectionLossListener implements ConnectionLossListener {

    private final Lobby lobby;

    @Override
    public void onConnectionLost(ClientConnection connection) {
        connection.getPlayerId()
                .filter(lobby::markDisconnected)
                .ifPresent(playerId -> log.info("Player lost the connection: connection={}, player={}",
                        connection.getId(), playerId));
    }
}
