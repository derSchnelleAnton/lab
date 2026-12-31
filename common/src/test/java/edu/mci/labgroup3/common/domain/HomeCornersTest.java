package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class HomeCornersTest {

    private static final int MAX_PLAYERS = 4;
    private static final int TWO_PLAYERS = 2;
    private static final int SMALLEST_SIZE = 3;
    private static final int DEFAULT_SIZE = 7;

    @ParameterizedTest(name = "{0}x{1}")
    @MethodSource("cornersInPlayerOrder")
    @DisplayName("FA-33: Players get the corners in the fixed order")
    void playersGetCornersInOrder(int rows, int cols, List<Position> corners) {
        for (int playerCount = 1; playerCount <= MAX_PLAYERS; playerCount++) {
            assertEquals(corners.subList(0, playerCount),
                    HomeCorners.forPlayers(playerCount, rows, cols),
                    "Corners for " + playerCount + " players");
        }
    }

    @Test
    @DisplayName("FA-33: Two players on a 3x3 board start at 0/0 and 2/2 (protocol example)")
    void twoPlayersOnSmallestBoardStartAtOppositeCorners() {
        assertEquals(List.of(new Position(0, 0), new Position(2, 2)),
                HomeCorners.forPlayers(TWO_PLAYERS, SMALLEST_SIZE, SMALLEST_SIZE));
    }

    @Test
    @DisplayName("FA-33: The list of home corners cannot be modified")
    void cornersAreUnmodifiable() {
        List<Position> corners =
                HomeCorners.forPlayers(TWO_PLAYERS, DEFAULT_SIZE, DEFAULT_SIZE);
        Position other = new Position(1, 1);

        assertThrows(UnsupportedOperationException.class, () -> corners.set(0, other));
        assertThrows(UnsupportedOperationException.class, () -> corners.add(other));
        assertThrows(UnsupportedOperationException.class, () -> corners.remove(0));
    }

    @ParameterizedTest(name = "{0} players")
    @ValueSource(ints = {-1, 0, 5})
    @DisplayName("FA-33: Player counts outside 1 to 4 are rejected")
    void invalidPlayerCountIsRejected(int playerCount) {
        assertThrows(IllegalArgumentException.class,
                () -> HomeCorners.forPlayers(playerCount, DEFAULT_SIZE, DEFAULT_SIZE));
    }

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({
            // Even
            "4, 7", "7, 4", "4, 4",
            // Smaller than 3
            "1, 7", "7, 1", "2, 7", "7, 2", "0, 7", "7, 0",
            // Negative and odd
            "-3, 7", "7, -3"})
    @DisplayName("FA-33: Even or too small dimensions are rejected")
    void invalidDimensionIsRejected(int rows, int cols) {
        assertThrows(IllegalArgumentException.class,
                () -> HomeCorners.forPlayers(TWO_PLAYERS, rows, cols));
    }

    /** Order: top left, bottom right, top right, bottom left. */
    private static Stream<Arguments> cornersInPlayerOrder() {
        return Stream.of(
                Arguments.of(3, 3, List.of(new Position(0, 0), new Position(2, 2),
                        new Position(0, 2), new Position(2, 0))),
                Arguments.of(7, 7, List.of(new Position(0, 0), new Position(6, 6),
                        new Position(0, 6), new Position(6, 0))),
                Arguments.of(5, 7, List.of(new Position(0, 0), new Position(4, 6),
                        new Position(0, 6), new Position(4, 0))));
    }
}
