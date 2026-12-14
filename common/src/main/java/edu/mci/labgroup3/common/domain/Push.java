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
 */
public record Push(int rowIndex, int columnIndex, Rotation rotation, Direction direction) {
}
