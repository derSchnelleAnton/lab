package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record BoardModel(int rows, int cols, List<TileModel> tiles, TileModel spareTile,
                         List<PlayerModel> pawns, Set<Coordinates> reachable, TurnState turnState,
                         InsertPosition lastPush) {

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

    public boolean isOwnTurn() {
        return pawns.stream().anyMatch(pawn -> pawn.active() && pawn.own());
    }

    public boolean canPush() {
        return isOwnTurn() && turnState == TurnState.WAITING_FOR_PUSH;
    }

    public boolean canMove() {
        return isOwnTurn() && turnState == TurnState.WAITING_FOR_MOVE;
    }

    public boolean canPass() {
        return isOwnTurn()
                && (turnState == TurnState.WAITING_FOR_BONUS_USE || turnState == TurnState.WAITING_FOR_MOVE);
    }

    public boolean canPushAt(InsertPosition position) {
        return canPush() && (lastPush == null || !position.isReverseOf(lastPush));
    }

    public boolean canMoveTo(Coordinates position) {
        return canMove()
                && reachable.contains(position)
                && pawnsAt(position).stream().allMatch(PlayerModel::own);
    }
}