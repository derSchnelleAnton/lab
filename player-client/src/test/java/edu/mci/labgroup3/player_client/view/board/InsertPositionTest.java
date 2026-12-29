package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class InsertPositionTest {

    // ---------- Insert positions ----------

    @Test
    @DisplayName("a 3 x 3 board has one insert position on each side")
    void all_smallestBoard_returnsOnePositionPerSide() {
        assertThat(InsertPosition.all(3, 3)).containsExactlyInAnyOrder(
                position(1, 0, Direction.RIGHT),
                position(1, 2, Direction.LEFT),
                position(0, 1, Direction.DOWN),
                position(2, 1, Direction.UP));
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"7, 7, 12", "5, 9, 12", "15, 15, 28"})
    @DisplayName("only odd rows and columns can be pushed")
    void all_returnsBothEndsOfOddRowsAndColumns(int rows, int cols, int expectedCount) {
        assertThat(InsertPosition.all(rows, cols)).hasSize(expectedCount);
    }

    // ---------- Reversing the last push ----------

    @ParameterizedTest(name = "{0}, {1} {2}: reverse = {3}")
    @CsvSource({
            "1, 6, LEFT,  true",
            "1, 0, RIGHT, false",
            "3, 6, LEFT,  false",
            "6, 1, UP,    false"})
    @DisplayName("only the opposite side of the same line reverses a push")
    void isReverseOf_pushFromTheLeftInRowOne(int row, int column, Direction direction, boolean expected) {
        InsertPosition lastPush = position(1, 0, Direction.RIGHT);

        assertThat(position(row, column, direction).isReverseOf(lastPush)).isEqualTo(expected);
    }

    // ---------- private helper methods ----------

    private static InsertPosition position(int row, int column, Direction direction) {
        return new InsertPosition(new Coordinates(row, column), direction);
    }
}