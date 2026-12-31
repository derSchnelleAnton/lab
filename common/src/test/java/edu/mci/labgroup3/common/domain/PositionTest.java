package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PositionTest {

    private static final int ROW = 2;
    private static final int COLUMN = 5;

    @Test
    @DisplayName("FA-11.2: Position keeps row and column")
    void positionKeepsRowAndColumn() {
        Position position = new Position(ROW, COLUMN);

        assertEquals(ROW, position.row());
        assertEquals(COLUMN, position.column());
    }

    @Test
    @DisplayName("FA-11.2: The origin 0/0 is a valid position")
    void originIsValid() {
        Position origin = new Position(0, 0);

        assertEquals(0, origin.row());
        assertEquals(0, origin.column());
    }

    @ParameterizedTest(name = "row = {0}")
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    @DisplayName("FA-11.2: A negative row is rejected")
    void negativeRowIsRejected(int negativeRow) {
        assertThrows(IllegalArgumentException.class, () -> new Position(negativeRow, COLUMN));
    }

    @ParameterizedTest(name = "column = {0}")
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    @DisplayName("FA-11.2: A negative column is rejected")
    void negativeColumnIsRejected(int negativeColumn) {
        assertThrows(IllegalArgumentException.class, () -> new Position(ROW, negativeColumn));
    }

    @Test
    @DisplayName("FA-11.2: Positions with the same row and column are equal")
    void samePositionsAreEqual() {
        Position first = new Position(ROW, COLUMN);
        Position second = new Position(ROW, COLUMN);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    @DisplayName("FA-11.2: Positions with swapped row and column are not equal")
    void swappedPositionsAreNotEqual() {
        assertNotEquals(new Position(ROW, COLUMN), new Position(COLUMN, ROW));
    }
}
