package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

public record PlayerModel(String playerId, String username, PawnStyle style,
                          Coordinates position, Coordinates home, int remainingTreasures,
                          boolean active, boolean own,
                          boolean connected, boolean left, boolean aiControlled) {
}
