package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import edu.mci.labgroup3.common.model.Direction;

class BoardTest {

    private static final int DEFAULT_ROWS = 7;
    private static final int DEFAULT_COLS = 7;

    // --- dimensions ---

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "7, 7", "5, 7", "7, 5", "3, 15", "15, 3", "15, 15"})
    @DisplayName("FA-02: board accepts odd dimensions from 3 to 15")
    void acceptsValidDimensions(int rows, int cols) {
        Board board = Board.createInitial(rows, cols);

        assertEquals(rows, board.getRows());
        assertEquals(cols, board.getCols());
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"4, 7", "7, 4", "6, 6", "14, 14"})
    @DisplayName("FA-02: board rejects even dimensions")
    void rejectsEvenDimensions(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> Board.createInitial(rows, cols));
    }

    // Odd values only, so that the lower limit is the only violated rule.
    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"1, 7", "7, 1", "1, 1", "-3, 7", "7, -3"})
    @DisplayName("FA-02: board rejects dimensions below 3")
    void rejectsTooSmallDimensions(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> Board.createInitial(rows, cols));
    }

    // Odd values only, so that the upper limit is the only violated rule.
    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"17, 7", "7, 17", "17, 17"})
    @DisplayName("FA-02: board rejects dimensions above 15")
    void rejectsTooLargeDimensions(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> Board.createInitial(rows, cols));
    }

    // --- tile matrix ---

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "7, 7", "5, 7", "7, 5"})
    @DisplayName("FA-08: every field of the rows x cols matrix holds a tile")
    void matrixHasOneTilePerField(int rows, int cols) {
        List<List<Tile>> tiles = Board.createInitial(rows, cols).getTiles();

        assertEquals(rows, tiles.size());
        for (List<Tile> row : tiles) {
            assertEquals(cols, row.size());
            for (Tile tile : row) {
                assertNotNull(tile);
            }
        }
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "7, 7", "5, 7", "7, 5"})
    @DisplayName("FA-08: initial board has fixed tiles exactly where row and column index are even")
    void fixedTilesAreExactlyAtEvenPositions(int rows, int cols) {
        List<List<Tile>> tiles = Board.createInitial(rows, cols).getTiles();

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                boolean expectedFixed = isEven(row) && isEven(col);
                assertEquals(expectedFixed, tiles.get(row).get(col).isFixed(),
                    "isFixed at row " + row + ", column " + col);
            }
        }
    }

    // --- shapes of fixed tiles ---

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "7, 7", "5, 7"})
    @DisplayName("FA-08: corner tiles have two entrances pointing into the board")
    void cornerTilesPointIntoBoard(int rows, int cols) {
        List<List<Tile>> tiles = Board.createInitial(rows, cols).getTiles();

        assertEntrances(tiles, 0, 0, Set.of(Direction.DOWN, Direction.RIGHT));
        assertEntrances(tiles, 0, cols - 1, Set.of(Direction.DOWN, Direction.LEFT));
        assertEntrances(tiles, rows - 1, 0, Set.of(Direction.UP, Direction.RIGHT));
        assertEntrances(tiles, rows - 1, cols - 1, Set.of(Direction.UP, Direction.LEFT));
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "7, 7", "5, 7"})
    @DisplayName("FA-08: other fixed tiles have three entrances, closed toward the board edge")
    void otherFixedTilesAreTShaped(int rows, int cols) {
        List<List<Tile>> tiles = Board.createInitial(rows, cols).getTiles();

        for (int row = 0; row < rows; row += 2) {
            for (int col = 0; col < cols; col += 2) {
                if (isCorner(row, col, rows, cols)) {
                    continue;
                }
                List<Direction> entrances = tiles.get(row).get(col).getEntrances();
                String position = "row " + row + ", column " + col;

                assertEquals(3, Set.copyOf(entrances).size(), position);
                assertEquals(3, entrances.size(), position);
                if (row == 0) {
                    assertFalse(entrances.contains(Direction.UP), position);
                }
                if (row == rows - 1) {
                    assertFalse(entrances.contains(Direction.DOWN), position);
                }
                if (col == 0) {
                    assertFalse(entrances.contains(Direction.LEFT), position);
                }
                if (col == cols - 1) {
                    assertFalse(entrances.contains(Direction.RIGHT), position);
                }
            }
        }
    }

    // --- spare tile and last push ---

    @Test
    @DisplayName("FA-08: initial board has a spare tile")
    void hasSpareTile() {
        Board board = Board.createInitial(DEFAULT_ROWS, DEFAULT_COLS);

        assertNotNull(board.getSpareTile());
        assertFalse(board.getSpareTile().isFixed());
        assertTrue(board.getSpareTile().getEntrances().size() >= 2);
    }

    @Test
    @DisplayName("FA-08: initial board has no last push")
    void hasNoLastPushInitially() {
        Board board = Board.createInitial(DEFAULT_ROWS, DEFAULT_COLS);

        assertTrue(board.getLastPush().isEmpty());
    }

    private static void assertEntrances(List<List<Tile>> tiles, int row, int col, Set<Direction> expected) {
        List<Direction> entrances = tiles.get(row).get(col).getEntrances();
        String position = "row " + row + ", column " + col;

        assertEquals(expected.size(), entrances.size(), position);
        assertEquals(expected, Set.copyOf(entrances), position);
    }

    private static boolean isCorner(int row, int col, int rows, int cols) {
        return (row == 0 || row == rows - 1) && (col == 0 || col == cols - 1);
    }

    private static boolean isEven(int index) {
        return index % 2 == 0;
    }
}
