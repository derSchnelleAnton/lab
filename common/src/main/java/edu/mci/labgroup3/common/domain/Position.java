package edu.mci.labgroup3.common.domain;

/**
 * Immutable position of a field on the board. The origin is the top left field.
 *
 * @param row    row index, not negative
 * @param column column index, not negative
 */
public record Position(int row, int column) {

    /**
     * Creates a validated position.
     *
     * @throws IllegalArgumentException if row or column is negative
     */
    public Position {
        if (row < 0) {
            throw new IllegalArgumentException("row must not be negative, got: " + row);
        }
        if (column < 0) {
            throw new IllegalArgumentException("column must not be negative, got: " + column);
        }
    }
}
