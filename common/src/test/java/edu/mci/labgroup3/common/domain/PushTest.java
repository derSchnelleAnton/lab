package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

// Rule source: asyncapi.yaml, schema Push (rowIndex and columnIndex >= 0).
class PushTest {

    // Valid values that differ from each other and from the first enum constants, so that mixed-up parameters are noticed.
    private static final int ROW_INDEX = 3;
    private static final int COLUMN_INDEX = 5;
    private static final Rotation ROTATION = Rotation.ROTATION_90;
    private static final Direction DIRECTION = Direction.DOWN;

    private static final int ZERO = 0;
    private static final int NEGATIVE = -1;

    // --- valid push ---

    @Test
    @DisplayName("FA-08: valid push is accepted and keeps all values")
    void acceptsValidPush() {
        Push push = new Push(ROW_INDEX, COLUMN_INDEX, ROTATION, DIRECTION);

        assertEquals(ROW_INDEX, push.rowIndex());
        assertEquals(COLUMN_INDEX, push.columnIndex());
        assertEquals(ROTATION, push.rotation());
        assertEquals(DIRECTION, push.direction());
    }

    // --- indices ---

    @Test
    @DisplayName("FA-08: rowIndex = 0 is accepted")
    void acceptsZeroRowIndex() {
        Push push = new Push(ZERO, COLUMN_INDEX, ROTATION, DIRECTION);

        assertEquals(ZERO, push.rowIndex());
    }

    @Test
    @DisplayName("FA-08: columnIndex = 0 is accepted")
    void acceptsZeroColumnIndex() {
        Push push = new Push(ROW_INDEX, ZERO, ROTATION, DIRECTION);

        assertEquals(ZERO, push.columnIndex());
    }

    @Test
    @DisplayName("FA-08: negative rowIndex is rejected")
    void rejectsNegativeRowIndex() {
        assertThrows(IllegalArgumentException.class, () -> new Push(NEGATIVE, COLUMN_INDEX, ROTATION, DIRECTION));
    }

    @Test
    @DisplayName("FA-08: negative columnIndex is rejected")
    void rejectsNegativeColumnIndex() {
        assertThrows(IllegalArgumentException.class, () -> new Push(ROW_INDEX, NEGATIVE, ROTATION, DIRECTION));
    }

    // --- rotation and direction ---

    @Test
    @DisplayName("FA-08: null rotation is rejected")
    void rejectsNullRotation() {
        assertThrows(IllegalArgumentException.class, () -> new Push(ROW_INDEX, COLUMN_INDEX, null, DIRECTION));
    }

    @Test
    @DisplayName("FA-08: null direction is rejected")
    void rejectsNullDirection() {
        assertThrows(IllegalArgumentException.class, () -> new Push(ROW_INDEX, COLUMN_INDEX, ROTATION, null));
    }
}
