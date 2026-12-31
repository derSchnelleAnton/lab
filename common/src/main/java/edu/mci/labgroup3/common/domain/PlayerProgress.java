package edu.mci.labgroup3.common.domain;

import java.util.Optional;

/**
 * Immutable progress of one player: figure position, home corner and the treasure cards still
 * to collect.
 *
 * @param position the current position of the figure
 * @param home     the home corner, where the figure started
 * @param cards    the cards still to collect
 */
public record PlayerProgress(Position position, Position home, TreasureCards cards) {

    /**
     * The result of a move.
     *
     * @param progress  the progress after the move
     * @param collected the treasure collected by the move, empty if none
     */
    public record MoveResult(PlayerProgress progress, Optional<Treasure> collected) {
    }

    /**
     * Creates a validated progress.
     *
     * @throws IllegalArgumentException if an argument is null
     */
    public PlayerProgress {
        if (position == null || home == null || cards == null) {
            throw new IllegalArgumentException("Position, home and cards must not be null");
        }
    }

    /**
     * Moves the figure to the target field. If the field carries the treasure of the current
     * card, that card is collected. Only the target field counts, treasures on the way do not.
     * Reachability and occupation are not checked here.
     *
     * @param target the target field, inside the board
     * @param board  the board the move is made on; it is not changed
     * @return the new progress and the collected treasure, if any
     * @throws IllegalArgumentException if target or board is null or target is outside the board
     */
    public MoveResult moveTo(Position target, Board board) {
        if (target == null || board == null) {
            throw new IllegalArgumentException("Target and board must not be null");
        }
        if (target.row() >= board.getRows() || target.column() >= board.getCols()) {
            throw new IllegalArgumentException("Target " + target + " is outside the board");
        }
        Tile tile = board.getTiles().get(target.row()).get(target.column());
        Optional<Treasure> collected = cards.current()
                .filter(card -> tile.getTreasure().map(t -> t.id() == card.id()).orElse(false));
        TreasureCards remaining = collected.isPresent() ? cards.withoutCurrent() : cards;
        return new MoveResult(new PlayerProgress(target, home, remaining), collected);
    }

    /**
     * Tells whether the player has won: all cards collected and back on the home corner.
     *
     * @return true if the winning condition is met
     */
    public boolean hasWon() {
        return cards.remainingCount() == 0 && position.equals(home);
    }
}
