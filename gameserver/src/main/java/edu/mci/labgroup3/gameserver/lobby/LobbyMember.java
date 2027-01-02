package edu.mci.labgroup3.gameserver.lobby;

import lombok.Getter;
import lombok.ToString;

import edu.mci.labgroup3.common.model.PlayerColor;

/**
 * A player who has a seat in the lobby. Like the lobby, it is only accessed under the state lock.
 *
 * <p>Implements FA-06 and SA-02.
 */
@Getter
@ToString
public class LobbyMember {

    private final String playerId;
    private final String username;
    private final PlayerColor playerColor;
    /** Secret of this player, so it is kept out of the text form used in logs. */
    @ToString.Exclude
    private final String identifierToken;
    private boolean isConnected = true;

    LobbyMember(String playerId, String username, PlayerColor playerColor, String identifierToken) {
        this.playerId = playerId;
        this.username = username;
        this.playerColor = playerColor;
        this.identifierToken = identifierToken;
    }

    void disconnect() {
        isConnected = false;
    }
}
