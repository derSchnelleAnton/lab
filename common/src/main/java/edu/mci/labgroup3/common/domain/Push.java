package edu.mci.labgroup3.common.domain;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Immutable domain representation of a push of the spare tile into the board.
 *
 * @param rowIndex    row of the insertion position
 * @param columnIndex column of the insertion position
 * @param rotation    orientation of the inserted tile
 * @param direction   direction of movement into the board
 * @throws IllegalArgumentException if an index is negative, or rotation or direction is null
 */
public record Push(int rowIndex, int columnIndex, Rotation rotation, Direction direction) {

    /**
     * Creates a validated push.
     *
     * @throws IllegalArgumentException if an index is negative, or rotation or direction is null
     */
    public Push {
        if (rowIndex < 0) {
            throw new IllegalArgumentException("rowIndex must not be negative, got: " + rowIndex);
        }
        if (columnIndex < 0) {
            throw new IllegalArgumentException("columnIndex must not be negative, got: " + columnIndex);
        }
        if (rotation == null) {
            throw new IllegalArgumentException("rotation must not be null");
        }
        if (direction == null) {
            throw new IllegalArgumentException("direction must not be null");
        }
    }
}
