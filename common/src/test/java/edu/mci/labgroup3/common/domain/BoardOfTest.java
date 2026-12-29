package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

class BoardOfTest {

    private static final int SIZE = 3;
    private static final int LAST = SIZE - 1;
    /** The only line of a 3x3 board that can be pushed. */
    private static final int PUSHABLE_LINE = 1;

    private static final Treasure TREASURE = new Treasure(7, "Owl");
    private static final Bonus BONUS = new Bonus(BonusType.SWAP);

    // ------------------------------------------------------------ valid boards

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({"3, 3", "5, 7", "7, 5"})
    @DisplayName("FA-11.2: Board.of keeps dimensions, tiles and spare tile")
    void ofKeepsDimensionsAndTiles(int rows, int cols) {
        List<List<Tile>> tiles = grid(rows, cols);
        Tile spare = plainTile();

        Board board = Board.of(tiles, spare);

        assertEquals(rows, board.getRows());
        assertEquals(cols, board.getCols());
        // Tile has no equals, so this checks that every tile is at its place.
        assertEquals(tiles, board.getTiles());
        assertSame(spare, board.getSpareTile());
    }

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({"17, 17", "3, 17", "17, 3"})
    @DisplayName("FA-11.2: Board.of has no upper limit for the dimensions")
    void ofHasNoUpperLimit(int rows, int cols) {
        Board board = Board.of(grid(rows, cols), plainTile());

        assertEquals(rows, board.getRows());
        assertEquals(cols, board.getCols());
    }

    @Test
    @DisplayName("FA-11.2: Board.of creates a board without lastPush")
    void ofHasNoLastPush() {
        assertEquals(Optional.empty(), Board.of(grid(SIZE, SIZE), plainTile()).getLastPush());
    }

    @Test
    @DisplayName("FA-11.2: Board.of accepts fixed and mobile tiles at any position")
    void ofDoesNotCheckPositionsOfFixedTiles() {
        // createInitial has a mobile tile in the centre and fixed tiles in the corners.
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        Tile fixedCentre = new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, null, null, true);
        tiles.get(1).set(1, fixedCentre);

        Board board = Board.of(tiles, plainTile());

        assertEquals(tiles, board.getTiles());
    }

    @Test
    @DisplayName("FA-11.2: Board.of accepts unmodifiable rows created by List.of")
    void ofAcceptsUnmodifiableRows() {
        // Lists from List.of throw a NullPointerException on contains(null).
        List<List<Tile>> tiles = List.of(
                List.of(plainTile(), plainTile(), plainTile()),
                List.of(plainTile(), plainTile(), plainTile()),
                List.of(plainTile(), plainTile(), plainTile()));

        Board board = Board.of(tiles, plainTile());

        assertEquals(tiles, board.getTiles());
    }

    @Test
    @DisplayName("FA-11.2: Board.of accepts the tiles of an existing board")
    void ofAcceptsTilesOfExistingBoard() {
        Board initial = Board.createInitial(SIZE, SIZE);

        Board board = Board.of(initial.getTiles(), initial.getSpareTile());

        assertEquals(initial.getTiles(), board.getTiles());
        assertSame(initial.getSpareTile(), board.getSpareTile());
    }

    // ------------------------------------------------------ treasure and bonus

    @Test
    @DisplayName("FA-11.2: Board.of keeps the treasure of the spare tile")
    void ofKeepsTreasureOfSpareTile() {
        Board board = Board.of(grid(SIZE, SIZE), treasureTile());

        assertEquals(Optional.of(TREASURE), board.getSpareTile().getTreasure());
        assertEquals(Optional.empty(), board.getSpareTile().getBonus());
    }

    @Test
    @DisplayName("FA-11.2: Board.of keeps the bonus of the spare tile")
    void ofKeepsBonusOfSpareTile() {
        Board board = Board.of(grid(SIZE, SIZE), bonusTile());

        assertEquals(Optional.of(BONUS), board.getSpareTile().getBonus());
        assertEquals(Optional.empty(), board.getSpareTile().getTreasure());
    }

    @Test
    @DisplayName("FA-11.2: Board.of keeps treasure and bonus of tiles on the board")
    void ofKeepsTreasureAndBonusOnBoard() {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        tiles.get(0).set(1, treasureTile());
        tiles.get(LAST).set(0, bonusTile());

        Board board = Board.of(tiles, plainTile());

        assertEquals(Optional.of(TREASURE), board.getTiles().get(0).get(1).getTreasure());
        assertEquals(Optional.of(BONUS), board.getTiles().get(LAST).get(0).getBonus());
    }

    /** Closes the gap in BoardPushTest, which cannot build boards with treasures or bonuses. */
    @Test
    @DisplayName("FA-11.2: Treasure and bonus survive a push on a board created by Board.of")
    void treasureAndBonusSurvivePush() {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        tiles.get(PUSHABLE_LINE).set(LAST, bonusTile());
        Board board = Board.of(tiles, treasureTile());

        Board after = board.push(
                new Push(PUSHABLE_LINE, 0, Rotation.ROTATION_90, Direction.RIGHT));

        assertEquals(Optional.of(TREASURE),
                after.getTiles().get(PUSHABLE_LINE).get(0).getTreasure());
        assertEquals(Optional.of(BONUS), after.getSpareTile().getBonus());
    }

    // --------------------------------------------------------- defensive copies

    @Test
    @DisplayName("FA-11.2: Changing the passed lists later does not change the board")
    void laterChangesOfPassedListsDoNotChangeBoard() {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        List<List<Tile>> expected = tiles.stream().map(List::copyOf).toList();
        Board board = Board.of(tiles, plainTile());

        tiles.get(0).set(0, plainTile());
        tiles.get(1).clear();
        tiles.remove(LAST);

        assertEquals(expected, board.getTiles());
        assertEquals(SIZE, board.getRows());
        assertEquals(SIZE, board.getCols());
    }

    @Test
    @DisplayName("FA-11.2: The rows returned by getTiles cannot be modified")
    void rowListIsUnmodifiable() {
        List<List<Tile>> tiles = Board.of(grid(SIZE, SIZE), plainTile()).getTiles();
        List<Tile> otherRow = List.of(plainTile(), plainTile(), plainTile());

        assertThrows(UnsupportedOperationException.class, () -> tiles.set(0, otherRow));
    }

    @Test
    @DisplayName("FA-11.2: The tiles within a row returned by getTiles cannot be modified")
    void tilesWithinRowAreUnmodifiable() {
        List<Tile> firstRow = Board.of(grid(SIZE, SIZE), plainTile()).getTiles().getFirst();
        Tile otherTile = plainTile();

        assertThrows(UnsupportedOperationException.class, () -> firstRow.set(0, otherTile));
    }

    // --------------------------------------------------------------- validation

    @Test
    @DisplayName("FA-11.2: Null tiles are rejected")
    void nullTilesAreRejected() {
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(null, spare));
    }

    @Test
    @DisplayName("FA-11.2: A null spare tile is rejected")
    void nullSpareTileIsRejected() {
        List<List<Tile>> tiles = grid(SIZE, SIZE);

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, null));
    }

    @ParameterizedTest(name = "row {0}")
    @CsvSource({"0", "1", "2"})
    @DisplayName("FA-11.2: A null row is rejected")
    void nullRowIsRejected(int nullRow) {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        tiles.set(nullRow, null);
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    @ParameterizedTest(name = "row {0}, column {1}")
    @CsvSource({"0, 0", "1, 1", "2, 2"})
    @DisplayName("FA-11.2: A null tile is rejected")
    void nullTileIsRejected(int row, int column) {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        tiles.get(row).set(column, null);
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    @Test
    @DisplayName("FA-11.2: A board without rows is rejected")
    void noRowsAreRejected() {
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(List.of(), spare));
    }

    @Test
    @DisplayName("FA-11.2: A board with only empty rows is rejected")
    void onlyEmptyRowsAreRejected() {
        List<List<Tile>> tiles = grid(SIZE, 0);
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    @ParameterizedTest(name = "row {0} has {1} tiles")
    @CsvSource({"0, 5", "1, 5", "2, 5", "2, 1", "2, 0"})
    @DisplayName("FA-11.2: Rows of different length are rejected")
    void nonRectangularTilesAreRejected(int differentRow, int length) {
        List<List<Tile>> tiles = grid(SIZE, SIZE);
        tiles.set(differentRow, row(length));
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({"4, 3", "3, 4", "4, 4", "6, 7", "18, 17"})
    @DisplayName("FA-11.2: Even dimensions are rejected")
    void evenDimensionsAreRejected(int rows, int cols) {
        List<List<Tile>> tiles = grid(rows, cols);
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({"1, 1", "1, 3", "3, 1", "2, 3", "3, 2"})
    @DisplayName("FA-11.2: Dimensions smaller than 3 are rejected")
    void tooSmallDimensionsAreRejected(int rows, int cols) {
        List<List<Tile>> tiles = grid(rows, cols);
        Tile spare = plainTile();

        assertThrows(IllegalArgumentException.class, () -> Board.of(tiles, spare));
    }

    // ----------------------------------------------------------------- helpers

    /** Mutable grid of distinct tile instances. */
    private static List<List<Tile>> grid(int rows, int cols) {
        List<List<Tile>> tiles = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            tiles.add(row(cols));
        }
        return tiles;
    }

    private static List<Tile> row(int length) {
        List<Tile> row = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            row.add(plainTile());
        }
        return row;
    }

    private static Tile plainTile() {
        return tile(null, null);
    }

    private static Tile treasureTile() {
        return tile(TREASURE, null);
    }

    private static Tile bonusTile() {
        return tile(null, BONUS);
    }

    private static Tile tile(Treasure treasure, Bonus bonus) {
        return new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, treasure, bonus, false);
    }
}
