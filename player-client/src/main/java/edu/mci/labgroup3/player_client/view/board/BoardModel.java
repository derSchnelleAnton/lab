package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record BoardModel(int rows, int cols, List<TileModel> tiles, TileModel spareTile,
                         List<PlayerModel> pawns, Set<Coordinates> reachable, TurnState turnState) {

    public BoardModel {
        if (tiles.size() != rows * cols) {
            throw new IllegalArgumentException(
                    "Erwartet %d Kacheln (%dx%d), erhalten: %d".formatted(rows * cols, rows, cols, tiles.size()));
        }
    }

    public TileModel tileAt(Coordinates position) {
        return tiles.get(position.getRow() * cols + position.getColumn());
    }

    public List<PlayerModel> pawnsAt(Coordinates position) {
        return pawns.stream().filter(pawn -> !pawn.left() && position.equals(pawn.position())).toList();
    }

    public List<PlayerModel> homesAt(Coordinates position) {
        return pawns.stream().filter(pawn -> !pawn.left() && position.equals(pawn.home())).toList();
    }

    public Optional<PlayerModel> activePlayer() {
        return pawns.stream().filter(PlayerModel::active).findFirst();
    }
}