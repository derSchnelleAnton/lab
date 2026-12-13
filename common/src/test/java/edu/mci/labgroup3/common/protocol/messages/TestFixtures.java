package edu.mci.labgroup3.common.protocol.messages;

import java.util.List;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;

/**
 * Fixtures used by ServerMessages and ClientMessages.
 * No access modifiers like private / protected etc. = accessible in same package only.
 */
final class TestFixtures {

    private TestFixtures() {
    }

    static GameSettings settings() {
        return new GameSettings(new GameSettings.BoardSize(7, 7), 4, 6, 1800, 60, 120);
    }

    static Tile cornerTile() {
        return new Tile(List.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_90, true);
    }

    static Tile spareTile() {
        return new Tile(List.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_90, false);
    }

    static GameStateUpdate.GameStateUpdateData.Player playerAtHome() {
        GameStateUpdate.GameStateUpdateData.Player player =
            new GameStateUpdate.GameStateUpdateData.Player(
                "p-101", "Alice", PlayerColor.RED, new Coordinates(0, 0),
                6, List.of(BonusType.BEAM), true, false, false);
        player.setCurrentPosition(new Coordinates(0, 0));
        return player;
    }

    static GameStateUpdate.GameStateUpdateData.Player playerHasLeft() {
        // currentPosition stays null, the figure was removed from the board.
        return new GameStateUpdate.GameStateUpdateData.Player(
            "p-101", "Alice", PlayerColor.RED, new Coordinates(0, 0),
            6, List.of(), false, true, false);
    }
}
