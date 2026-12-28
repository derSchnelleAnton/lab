package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

class BoardPushTest {

    private static final int SQUARE_SIZE = 7;
    private static final int RECT_ROWS = 5;
    private static final int RECT_COLS = 7;
    private static final int SMALLEST_SIZE = 3;

    /** First pushable line; the only one on the smallest board. */
    private static final int FIRST_LINE = 1;
    private static final int MIDDLE_LINE = 3;
    /** Last pushable line of the square board. Pushing RIGHT here ejects an L-shaped tile. */
    private static final int LAST_LINE = 5;

    private static final Set<Direction> VERTICAL = EnumSet.of(Direction.UP, Direction.DOWN);
    private static final Set<Direction> HORIZONTAL = EnumSet.of(Direction.LEFT, Direction.RIGHT);

    // ---------------------------------------------------------------- shifting

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: Push inserts the rotated spare tile and shifts the line by one")
    void pushInsertsSpareTileAndShiftsLine(int rows, int cols, Push push) {
        Board before = Board.createInitial(rows, cols);

        Board after = before.push(push);

        List<Position> line = lineInPushOrder(before, push);
        // The initial spare tile is straight (UP/DOWN); all valid pushes here use a quarter turn.
        assertEquals(new TileContent(HORIZONTAL, Rotation.ROTATION_90,
                        Optional.empty(), Optional.empty(), false),
                contentAt(after, line.getFirst()));
        for (int i = 1; i < line.size(); i++) {
            assertEquals(contentAt(before, line.get(i - 1)), contentAt(after, line.get(i)),
                    "Tile at " + line.get(i) + " must come from " + line.get(i - 1));
        }
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: The tile pushed out at the opposite edge becomes the new spare tile")
    void pushedOutTileBecomesSpareTile(int rows, int cols, Push push) {
        Board before = Board.createInitial(rows, cols);

        Board after = before.push(push);

        Position oppositeEdge = lineInPushOrder(before, push).getLast();
        assertEquals(contentAt(before, oppositeEdge), contentOf(after.getSpareTile()));
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: Tiles outside the pushed line and the dimensions stay unchanged")
    void tilesOutsidePushedLineStayUnchanged(int rows, int cols, Push push) {
        Board before = Board.createInitial(rows, cols);

        Board after = before.push(push);

        assertEquals(rows, after.getRows());
        assertEquals(cols, after.getCols());
        assertEquals(rows, after.getTiles().size());
        after.getTiles().forEach(row -> assertEquals(cols, row.size()));

        List<Position> line = lineInPushOrder(before, push);
        for (Position position : allPositions(before)) {
            if (!line.contains(position)) {
                assertEquals(contentAt(before, position), contentAt(after, position),
                        "Tile at " + position + " must not change");
            }
        }
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: Fixed tiles never move")
    void fixedTilesNeverMove(int rows, int cols, Push push) {
        Board before = Board.createInitial(rows, cols);

        Board after = before.push(push);

        for (Position position : allPositions(before)) {
            TileContent original = contentAt(before, position);
            TileContent current = contentAt(after, position);
            assertEquals(original.fixed(), current.fixed(),
                    "Fixed state at " + position + " must not change");
            if (original.fixed()) {
                assertEquals(original, current, "Fixed tile at " + position + " must not change");
            }
        }
        assertFalse(after.getSpareTile().isFixed());
    }

    // ------------------------------------------------- immutability and lastPush

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: Push returns a new board and leaves the original unchanged")
    void pushLeavesOriginalBoardUnchanged(int rows, int cols, Push push) {
        Board original = Board.createInitial(rows, cols);
        List<List<TileContent>> tilesBefore = contentsOf(original);
        TileContent spareBefore = contentOf(original.getSpareTile());

        Board after = original.push(push);

        assertNotSame(original, after);
        assertEquals(tilesBefore, contentsOf(original));
        assertEquals(spareBefore, contentOf(original.getSpareTile()));
        assertEquals(Optional.empty(), original.getLastPush());
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("validPushes")
    @DisplayName("FA-11.1: The new board remembers the push as lastPush")
    void newBoardRemembersPush(int rows, int cols, Push push) {
        Board after = Board.createInitial(rows, cols).push(push);

        assertEquals(Optional.of(push), after.getLastPush());
    }

    @Test
    @DisplayName("FA-11.1: A second push replaces lastPush only on the newest board")
    void secondPushReplacesLastPushOnlyOnNewBoard() {
        Push first = squarePush(Direction.RIGHT, FIRST_LINE);
        Push second = squarePush(Direction.DOWN, MIDDLE_LINE);
        Board afterFirst = squareBoard().push(first);

        Board afterSecond = afterFirst.push(second);

        assertEquals(Optional.of(first), afterFirst.getLastPush());
        assertEquals(Optional.of(second), afterSecond.getLastPush());
    }

    // ---------------------------------------------------------------- rotation

    @ParameterizedTest(name = "{0}")
    @EnumSource(Rotation.class)
    @DisplayName("FA-11.1: The push rotation is applied to a straight spare tile")
    void pushRotationIsAppliedToStraightTile(Rotation rotation) {
        Push push = edgePush(SQUARE_SIZE, SQUARE_SIZE, Direction.RIGHT, FIRST_LINE, rotation);

        Tile inserted = insertedTile(squareBoard().push(push), push);

        Set<Direction> expected = switch (rotation) {
            case ROTATION_0, ROTATION_180 -> VERTICAL;
            case ROTATION_90, ROTATION_270 -> HORIZONTAL;
        };
        assertEquals(expected, Set.copyOf(inserted.getEntrances()));
        assertEquals(rotation, inserted.getRotation());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Rotation.class)
    @DisplayName("FA-11.1: The push rotation turns an L-shaped spare tile clockwise")
    void pushRotationTurnsLShapedTileClockwise(Rotation rotation) {
        Board board = squareBoard().push(squarePush(Direction.RIGHT, LAST_LINE));
        // Precondition: the ejected tile is L-shaped, so the turning direction is visible.
        assertEquals(Set.of(Direction.UP, Direction.RIGHT),
                Set.copyOf(board.getSpareTile().getEntrances()));
        Push push = edgePush(SQUARE_SIZE, SQUARE_SIZE, Direction.RIGHT, FIRST_LINE, rotation);

        Tile inserted = insertedTile(board.push(push), push);

        Set<Direction> expected = switch (rotation) {
            case ROTATION_0 -> Set.of(Direction.UP, Direction.RIGHT);
            case ROTATION_90 -> Set.of(Direction.RIGHT, Direction.DOWN);
            case ROTATION_180 -> Set.of(Direction.DOWN, Direction.LEFT);
            case ROTATION_270 -> Set.of(Direction.LEFT, Direction.UP);
        };
        assertEquals(expected, Set.copyOf(inserted.getEntrances()));
        assertEquals(rotation, inserted.getRotation());
    }

    @Test
    @DisplayName("FA-11.1: The push rotation is a target, relative to the tile's current rotation")
    void pushRotationIsRelativeToCurrentRotation() {
        Push unrotated = smallestBoardPush(Rotation.ROTATION_0);
        Push quarterTurn = smallestBoardPush(Rotation.ROTATION_90);
        Push threeQuarterTurn = smallestBoardPush(Rotation.ROTATION_270);
        // Two pushes eject the L-shaped tile from the centre of the 3x3 board.
        Board board = Board.createInitial(SMALLEST_SIZE, SMALLEST_SIZE)
                .push(unrotated)
                .push(unrotated)
                .push(quarterTurn);
        // The L-shaped tile now lies at the edge; push it all the way through the line.
        for (int i = 0; i < SMALLEST_SIZE; i++) {
            board = board.push(unrotated);
        }
        // Precondition: the spare tile is L-shaped and already turned by 90 degrees.
        assertEquals(Rotation.ROTATION_90, board.getSpareTile().getRotation());
        assertEquals(Set.of(Direction.RIGHT, Direction.DOWN),
                Set.copyOf(board.getSpareTile().getEntrances()));

        Tile inserted = insertedTile(board.push(threeQuarterTurn), threeQuarterTurn);

        assertEquals(Set.of(Direction.LEFT, Direction.UP), Set.copyOf(inserted.getEntrances()));
        assertEquals(Rotation.ROTATION_270, inserted.getRotation());
    }

    // ------------------------------------------------------ treasure and bonus

    /**
     * Limitation: createInitial places no treasures or bonuses and Board has no other public
     * factory, so both are empty here. The test cannot detect a treasure or bonus being lost.
     */
    @Test
    @DisplayName("FA-11.1: A pushed-out tile keeps treasure and bonus when it is pushed in again")
    void reinsertedTileKeepsTreasureAndBonus() {
        Push first = squarePush(Direction.RIGHT, LAST_LINE);
        Push second = squarePush(Direction.DOWN, FIRST_LINE);
        Board initial = squareBoard();
        Tile pushedOut = tileAt(initial, lineInPushOrder(initial, first).getLast());

        Board afterFirst = initial.push(first);
        Tile inserted = insertedTile(afterFirst.push(second), second);

        assertEquals(pushedOut.getTreasure(), afterFirst.getSpareTile().getTreasure());
        assertEquals(pushedOut.getBonus(), afterFirst.getSpareTile().getBonus());
        assertEquals(pushedOut.getTreasure(), inserted.getTreasure());
        assertEquals(pushedOut.getBonus(), inserted.getBonus());
    }

    // --------------------------------------------------------- rejected pushes

    @Test
    @DisplayName("FA-11.1: A null push is rejected")
    void nullPushIsRejected() {
        Board board = squareBoard();

        assertThrows(IllegalArgumentException.class, () -> board.push(null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("evenLinePushes")
    @DisplayName("FA-11.1: Pushing an even line is rejected")
    void evenLineIsRejected(Push push) {
        Board board = squareBoard();

        assertThrows(IllegalArgumentException.class, () -> board.push(push));
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("pushesOutsideBoard")
    @DisplayName("FA-11.1: An insertion position outside the board is rejected")
    void positionOutsideBoardIsRejected(int rows, int cols, Push push) {
        Board board = Board.createInitial(rows, cols);

        assertThrows(IllegalArgumentException.class, () -> board.push(push));
    }

    @ParameterizedTest(name = "{0}x{1}: {2}")
    @MethodSource("pushesFromWrongEdge")
    @DisplayName("FA-11.1: An insertion position that does not match the direction is rejected")
    void positionNotMatchingDirectionIsRejected(int rows, int cols, Push push) {
        Board board = Board.createInitial(rows, cols);

        assertThrows(IllegalArgumentException.class, () -> board.push(push));
    }

    // ------------------------------------------------------------ counter push

    @ParameterizedTest(name = "{0}")
    @EnumSource(Direction.class)
    @DisplayName("FA-11.1: Directly reversing the last push is rejected, whatever the rotation")
    void directCounterPushIsRejected(Direction direction) {
        Board board = squareBoard().push(squarePush(direction, MIDDLE_LINE));

        for (Rotation rotation : Rotation.values()) {
            Push counterPush = edgePush(SQUARE_SIZE, SQUARE_SIZE,
                    opposite(direction), MIDDLE_LINE, rotation);
            assertThrows(IllegalArgumentException.class, () -> board.push(counterPush));
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Direction.class)
    @DisplayName("FA-11.1: Repeating the same push direction in the same line is allowed")
    void sameDirectionInSameLineIsAllowed(Direction direction) {
        Push push = squarePush(direction, MIDDLE_LINE);

        assertPushIsApplied(squareBoard().push(push), push);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Direction.class)
    @DisplayName("FA-11.1: The opposite direction in another line is allowed")
    void oppositeDirectionInOtherLineIsAllowed(Direction direction) {
        Board board = squareBoard().push(squarePush(direction, MIDDLE_LINE));

        assertPushIsApplied(board, squarePush(opposite(direction), FIRST_LINE));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Direction.class)
    @DisplayName("FA-11.1: The opposite direction is allowed after another push in between")
    void oppositeDirectionAfterOtherPushIsAllowed(Direction direction) {
        Board board = squareBoard()
                .push(squarePush(direction, MIDDLE_LINE))
                .push(squarePush(direction, FIRST_LINE));

        assertPushIsApplied(board, squarePush(opposite(direction), MIDDLE_LINE));
    }

    // --------------------------------------------------------- argument sources

    /** Every direction on a square, a non-square and the smallest board. */
    private static Stream<Arguments> validPushes() {
        return Stream.of(Direction.values()).flatMap(direction -> {
            // On the 5x7 board, column 5 exists but row 5 does not: detects swapped dimensions.
            int rectLine = isHorizontal(direction) ? MIDDLE_LINE : LAST_LINE;
            return Stream.of(
                    validPush(SQUARE_SIZE, SQUARE_SIZE, direction, MIDDLE_LINE),
                    validPush(RECT_ROWS, RECT_COLS, direction, rectLine),
                    validPush(SMALLEST_SIZE, SMALLEST_SIZE, direction, FIRST_LINE));
        });
    }

    private static Arguments validPush(int rows, int cols, Direction direction, int line) {
        return Arguments.of(rows, cols,
                edgePush(rows, cols, direction, line, Rotation.ROTATION_90));
    }

    private static Stream<Push> evenLinePushes() {
        int firstEvenLine = 0;
        int innerEvenLine = 2;
        int lastEvenLine = SQUARE_SIZE - 1;
        return Stream.of(Direction.values()).flatMap(direction ->
                Stream.of(firstEvenLine, innerEvenLine, lastEvenLine)
                        .map(line -> squarePush(direction, line)));
    }

    private static Stream<Arguments> pushesOutsideBoard() {
        // The dimensions are odd, so these lines pass the odd check and only fail the bounds.
        int rowOutside = RECT_ROWS;
        int columnOutside = RECT_COLS;
        return Stream.of(
                rectPush(rowOutside, 0, Direction.RIGHT),
                rectPush(rowOutside, RECT_COLS - 1, Direction.LEFT),
                rectPush(0, columnOutside, Direction.DOWN),
                rectPush(RECT_ROWS - 1, columnOutside, Direction.UP),
                // Valid line, but the insertion position lies just behind the edge.
                rectPush(FIRST_LINE, columnOutside, Direction.LEFT),
                rectPush(rowOutside, FIRST_LINE, Direction.UP));
    }

    private static Stream<Arguments> pushesFromWrongEdge() {
        int lastRow = RECT_ROWS - 1;
        int lastColumn = RECT_COLS - 1;
        return Stream.of(
                // Opposite edge
                rectPush(FIRST_LINE, lastColumn, Direction.RIGHT),
                rectPush(FIRST_LINE, 0, Direction.LEFT),
                rectPush(lastRow, FIRST_LINE, Direction.DOWN),
                rectPush(0, FIRST_LINE, Direction.UP),
                // Inside the board
                rectPush(FIRST_LINE, MIDDLE_LINE, Direction.RIGHT),
                rectPush(FIRST_LINE, MIDDLE_LINE, Direction.LEFT),
                rectPush(MIDDLE_LINE, FIRST_LINE, Direction.DOWN),
                rectPush(MIDDLE_LINE, FIRST_LINE, Direction.UP),
                // Edge index taken from the wrong dimension
                rectPush(FIRST_LINE, lastRow, Direction.LEFT));
    }

    private static Arguments rectPush(int row, int column, Direction direction) {
        return Arguments.of(RECT_ROWS, RECT_COLS,
                new Push(row, column, Rotation.ROTATION_0, direction));
    }

    // ----------------------------------------------------------------- helpers

    private static Board squareBoard() {
        return Board.createInitial(SQUARE_SIZE, SQUARE_SIZE);
    }

    private static Push squarePush(Direction direction, int line) {
        return edgePush(SQUARE_SIZE, SQUARE_SIZE, direction, line, Rotation.ROTATION_0);
    }

    private static Push smallestBoardPush(Rotation rotation) {
        return edgePush(SMALLEST_SIZE, SMALLEST_SIZE, Direction.RIGHT, FIRST_LINE, rotation);
    }

    /** Creates a push whose insertion position lies on the edge matching the direction. */
    private static Push edgePush(int rows, int cols, Direction direction, int line,
                                 Rotation rotation) {
        return switch (direction) {
            case RIGHT -> new Push(line, 0, rotation, direction);
            case LEFT -> new Push(line, cols - 1, rotation, direction);
            case DOWN -> new Push(0, line, rotation, direction);
            case UP -> new Push(rows - 1, line, rotation, direction);
        };
    }

    private static boolean isHorizontal(Direction direction) {
        return HORIZONTAL.contains(direction);
    }

    private static Direction opposite(Direction direction) {
        return switch (direction) {
            case UP -> Direction.DOWN;
            case DOWN -> Direction.UP;
            case LEFT -> Direction.RIGHT;
            case RIGHT -> Direction.LEFT;
        };
    }

    /** Positions of the pushed line, from the insertion position to the opposite edge. */
    private static List<Position> lineInPushOrder(Board board, Push push) {
        List<Position> line = new ArrayList<>();
        if (isHorizontal(push.direction())) {
            for (int col = 0; col < board.getCols(); col++) {
                line.add(new Position(push.rowIndex(), col));
            }
        } else {
            for (int row = 0; row < board.getRows(); row++) {
                line.add(new Position(row, push.columnIndex()));
            }
        }
        boolean startsAtFarEdge = push.direction() == Direction.LEFT
                || push.direction() == Direction.UP;
        return startsAtFarEdge ? line.reversed() : line;
    }

    private static List<Position> allPositions(Board board) {
        List<Position> positions = new ArrayList<>();
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                positions.add(new Position(row, col));
            }
        }
        return positions;
    }

    /** Asserts that the push succeeds and moves the line, including the ejected tile. */
    private static void assertPushIsApplied(Board before, Push push) {
        Board after = before.push(push);

        List<Position> line = lineInPushOrder(before, push);
        for (int i = 1; i < line.size(); i++) {
            assertEquals(contentAt(before, line.get(i - 1)), contentAt(after, line.get(i)));
        }
        assertEquals(contentAt(before, line.getLast()), contentOf(after.getSpareTile()));
        assertEquals(Optional.of(push), after.getLastPush());
    }

    private static Tile insertedTile(Board board, Push push) {
        return tileAt(board, new Position(push.rowIndex(), push.columnIndex()));
    }

    private static Tile tileAt(Board board, Position position) {
        return board.getTiles().get(position.row()).get(position.col());
    }

    private static TileContent contentAt(Board board, Position position) {
        return contentOf(tileAt(board, position));
    }

    private static TileContent contentOf(Tile tile) {
        return new TileContent(Set.copyOf(tile.getEntrances()), tile.getRotation(),
                tile.getTreasure(), tile.getBonus(), tile.isFixed());
    }

    private static List<List<TileContent>> contentsOf(Board board) {
        return board.getTiles().stream()
                .map(row -> row.stream().map(BoardPushTest::contentOf).toList())
                .toList();
    }

    private record Position(int row, int col) {
    }

    /** Comparable view of a tile, because Tile does not define equals. */
    private record TileContent(Set<Direction> entrances, Rotation rotation,
                               Optional<Treasure> treasure, Optional<Bonus> bonus,
                               boolean fixed) {
    }
}
