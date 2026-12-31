package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Boards are drawn with box characters; each line of a character is an entrance, e.g.
 * '└' is open to UP and RIGHT. Two fields are connected only if the lines of both characters
 * meet. Expected sets are drawn as masks of the same size, where '#' marks a reachable field.
 */
class BoardReachabilityTest {

    private static final char REACHABLE = '#';
    private static final Position TOP_LEFT = new Position(0, 0);
    private static final Position CENTRE_OF_3X3 = new Position(1, 1);

    /** A closed ring of 8 fields. The centre is open to all sides, but no neighbour opens to it. */
    private static final String[] RING_AROUND_CENTRE = {
            "┌─┐",
            "│┼│",
            "└─┘"};

    /** No two fields are connected. Wrapping around the edges would connect opposite edges. */
    private static final String[] ALL_ISOLATED = {
            "│─│",
            "─│─",
            "│─│"};

    /** Three separate corridors. */
    private static final String[] THREE_CORRIDORS = {
            "───────",
            "───────",
            "───────"};

    private static final String[] L_CURVE = {
            "─┐│",
            "│└─",
            "───"};

    /**
     * Three groups: 0/3 with 1/3 (a dead end), 3/3 alone, and all other 32 fields.
     * The large group contains a small loop at the top left and a large loop.
     */
    private static final String[] COMPLEX = {
            "┌─┐│┌─┐",
            "│┌┘│└┐│",
            "├┴──┐││",
            "│┌┐│└┘│",
            "└┘└──┴┘"};

    private static final String[] FULLY_CONNECTED_5X7 = {
            "┼┼┼┼┼┼┼",
            "┼┼┼┼┼┼┼",
            "┼┼┼┼┼┼┼",
            "┼┼┼┼┼┼┼",
            "┼┼┼┼┼┼┼"};

    // ------------------------------------------------------ reachablePositions

    @Test
    @DisplayName("FA-11.2: Only the start is reachable if all neighbours point away")
    void onlyStartIsReachableWithoutMatchingNeighbours() {
        assertEquals(Set.of(CENTRE_OF_3X3),
                board(RING_AROUND_CENTRE).reachablePositions(CENTRE_OF_3X3));
    }

    @Test
    @DisplayName("FA-11.2: A horizontal corridor is followed in both directions")
    void horizontalCorridorIsFollowed() {
        Board board = board(
                "│││",
                "───",
                "│││");
        Set<Position> expected = positions(
                "...",
                "###",
                "...");

        assertReachableFromEachOther(expected, board);
    }

    @Test
    @DisplayName("FA-11.2: A vertical corridor is followed in both directions")
    void verticalCorridorIsFollowed() {
        Board board = board(
                "─│─",
                "─│─",
                "─│─");
        Set<Position> expected = positions(
                ".#.",
                ".#.",
                ".#.");

        assertReachableFromEachOther(expected, board);
    }

    @Test
    @DisplayName("FA-11.2: A corridor is followed around corners")
    void curveIsFollowed() {
        Set<Position> expected = positions(
                "##.",
                ".##",
                "...");

        assertReachableFromEachOther(expected, board(L_CURVE));
    }

    @Test
    @DisplayName("FA-11.2: All three branches of a T-shaped tile are followed, not the closed side")
    void branchesOfTShapedTileAreFollowed() {
        // The tile above the T opens downwards, but the T is closed at the top.
        Board board = board(
                "│││",
                "─┬─",
                "│││");
        Set<Position> expected = positions(
                "...",
                "###",
                ".#.");

        assertReachableFromEachOther(expected, board);
    }

    @ParameterizedTest(name = "neighbour {0}/{1}")
    @CsvSource({"0, 1", "1, 0", "1, 2", "2, 1"})
    @DisplayName("FA-11.2: A passage open on one side only connects in neither direction")
    void oneSidedPassageDoesNotConnect(int row, int column) {
        // The centre opens to every neighbour, the neighbours do not open to the centre.
        Board board = board(RING_AROUND_CENTRE);
        Position neighbour = new Position(row, column);

        assertFalse(board.reachablePositions(CENTRE_OF_3X3).contains(neighbour));
        assertFalse(board.reachablePositions(neighbour).contains(CENTRE_OF_3X3));
    }

    @ParameterizedTest(name = "start {0}")
    @MethodSource("positionsOf3x3")
    @DisplayName("FA-11.2: Entrances towards the edge lead nowhere and do not wrap around")
    void entrancesTowardsEdgeLeadNowhere(Position start) {
        assertEquals(Set.of(start), board(ALL_ISOLATED).reachablePositions(start));
    }

    @Test
    @DisplayName("FA-11.2: Separate areas are not mixed")
    void separateAreasAreNotMixed() {
        Board board = board(THREE_CORRIDORS);
        Set<Position> top = positions(
                "#######",
                ".......",
                ".......");
        Set<Position> bottom = positions(
                ".......",
                ".......",
                "#######");

        assertReachableFromEachOther(top, board);
        assertReachableFromEachOther(bottom, board);
        for (Position from : top) {
            for (Position to : bottom) {
                assertEquals(Optional.empty(), board.shortestPathLength(from, to));
                assertEquals(Optional.empty(), board.shortestPathLength(to, from));
            }
        }
    }

    @Test
    @DisplayName("FA-11.2: Every field of a fully connected non-square board is reachable")
    void allFieldsOfConnectedBoardAreReachable() {
        Board board = board(FULLY_CONNECTED_5X7);

        assertReachableFromEachOther(allPositions(board), board);
    }

    @Test
    @DisplayName("FA-11.2: Loops, dead ends and isolated fields are handled on a complex board")
    void groupsOfComplexBoardAreFound() {
        Board board = board(COMPLEX);

        assertReachableFromEachOther(positions(
                "###.###",
                "###.###",
                "#######",
                "###.###",
                "#######"), board);
        assertReachableFromEachOther(positions(
                "...#...",
                "...#...",
                ".......",
                ".......",
                "......."), board);
        assertReachableFromEachOther(positions(
                ".......",
                ".......",
                ".......",
                "...#...",
                "......."), board);
    }

    @Test
    @DisplayName("FA-11.2: Reachability is symmetric")
    void reachabilityIsSymmetric() {
        Board board = board(COMPLEX);

        for (Position a : allPositions(board)) {
            for (Position b : allPositions(board)) {
                assertEquals(board.reachablePositions(a).contains(b),
                        board.reachablePositions(b).contains(a),
                        "Reachability of " + a + " and " + b + " must be symmetric");
            }
        }
    }

    @Test
    @DisplayName("FA-11.2: The start is always part of the result")
    void startIsAlwaysReachable() {
        Board board = board(COMPLEX);

        for (Position start : allPositions(board)) {
            assertTrue(board.reachablePositions(start).contains(start),
                    start + " must be reachable from itself");
        }
    }

    @Test
    @DisplayName("FA-11.2: A dead end contains the start and its single neighbour")
    void deadEndContainsStartAndSingleNeighbour() {
        Position deadEnd = new Position(0, 3);
        Position singleNeighbour = new Position(1, 3);

        assertEquals(Set.of(deadEnd, singleNeighbour),
                board(COMPLEX).reachablePositions(deadEnd));
    }

    @Test
    @DisplayName("FA-11.2: The spare tile does not affect reachability")
    void spareTileDoesNotAffectReachability() {
        Board straightSpare = Board.of(tiles(COMPLEX), tile('│'));
        Board crossSpare = Board.of(tiles(COMPLEX), tile('┼'));

        for (Position start : allPositions(straightSpare)) {
            assertEquals(straightSpare.reachablePositions(start),
                    crossSpare.reachablePositions(start));
        }
    }

    @Test
    @DisplayName("FA-11.2: A push changes which fields are reachable")
    void pushChangesReachability() {
        Board before = Board.of(tiles(
                "─┬─",
                "│──",
                "─┴─"), tile('│'));
        Position bottomRight = new Position(2, 2);

        // The spare tile is turned to '─' and moves '│' from the left edge into the centre:
        // ─┬─
        // ─│─
        // ─┴─
        Board after = before.push(new Push(1, 0, Rotation.ROTATION_90, Direction.RIGHT));

        assertEquals(positions(
                "###",
                "...",
                "..."), before.reachablePositions(TOP_LEFT));
        assertEquals(positions(
                "###",
                ".#.",
                "###"), after.reachablePositions(TOP_LEFT));
        assertEquals(Optional.empty(), before.shortestPathLength(TOP_LEFT, bottomRight));
        // 0/0 -> 0/1 -> 1/1 -> 2/1 -> 2/2
        assertEquals(Optional.of(4), after.shortestPathLength(TOP_LEFT, bottomRight));
    }

    @Test
    @DisplayName("FA-11.2: Reachable fields on the initial 3x3 board")
    void reachablePositionsOnInitial3x3Board() {
        // createInitial(3, 3):
        // ┌─┐
        // ─└│
        // └│┘
        Board board = Board.createInitial(3, 3);

        assertReachableFromEachOther(positions(
                "###",
                "..#",
                "..#"), board);
        for (Position isolated : positions(
                "...",
                "##.",
                "##.")) {
            assertEquals(Set.of(isolated), board.reachablePositions(isolated));
        }
    }

    @Test
    @DisplayName("FA-11.2: Reachable fields on the initial 7x7 board")
    void reachablePositionsOnInitial7x7Board() {
        // createInitial(7, 7):
        // ┌─┬│┬└┐
        // ─└│─└│─
        // ├│├└┬─┤
        // │─└│─└│
        // ├└┤─┴│┤
        // └│─└│─└
        // └─┴│┴└┘
        Board board = Board.createInitial(7, 7);

        // Group of the top left corner
        assertReachableFromEachOther(positions(
                "###....",
                "..#....",
                "..#....",
                "..#....",
                ".......",
                ".......",
                "......."), board);
        // Group at the right edge
        assertReachableFromEachOther(positions(
                ".......",
                ".......",
                "...####",
                "......#",
                "......#",
                "......#",
                "......."), board);
        // Group of the bottom left corner
        assertReachableFromEachOther(positions(
                ".......",
                ".......",
                ".......",
                ".......",
                ".......",
                ".......",
                "###...."), board);
    }

    @Test
    @DisplayName("FA-11.2: The set of reachable positions cannot be modified")
    void reachablePositionsAreUnmodifiable() {
        Set<Position> reachable = board(L_CURVE).reachablePositions(TOP_LEFT);
        Position unreachable = new Position(2, 0);

        assertThrows(UnsupportedOperationException.class, () -> reachable.add(unreachable));
        assertThrows(UnsupportedOperationException.class, () -> reachable.remove(TOP_LEFT));
    }

    @Test
    @DisplayName("FA-11.2: reachablePositions rejects a null start")
    void reachablePositionsRejectsNull() {
        Board board = board(RING_AROUND_CENTRE);

        assertThrows(IllegalArgumentException.class, () -> board.reachablePositions(null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("positionsOutside5x7")
    @DisplayName("FA-11.2: reachablePositions rejects a start outside the board")
    void reachablePositionsRejectsStartOutsideBoard(Position outside) {
        Board board = board(FULLY_CONNECTED_5X7);

        assertThrows(IllegalArgumentException.class, () -> board.reachablePositions(outside));
    }

    @Test
    @DisplayName("FA-11.2: The last field of a non-square board is a valid position")
    void lastFieldOfNonSquareBoardIsValid() {
        Board board = board(FULLY_CONNECTED_5X7);
        Position lastField = new Position(4, 6);

        assertTrue(board.reachablePositions(lastField).contains(lastField));
        assertEquals(Optional.of(0), board.shortestPathLength(lastField, lastField));
    }

    // ------------------------------------------------------ shortestPathLength

    @Test
    @DisplayName("FA-11.2: The path from a field to itself has length 0")
    void pathToSameFieldHasLengthZero() {
        Board board = board(COMPLEX);

        for (Position position : allPositions(board)) {
            // A new instance ensures that positions are compared by value.
            Position samePosition = new Position(position.row(), position.column());
            assertEquals(Optional.of(0), board.shortestPathLength(position, samePosition));
        }
    }

    @ParameterizedTest(name = "to column {0}")
    @CsvSource({"1", "2", "3", "4", "5", "6"})
    @DisplayName("FA-11.2: On a straight corridor the path length is the distance")
    void pathLengthOnStraightCorridor(int column) {
        assertPathLength(column, board(THREE_CORRIDORS),
                new Position(1, 0), new Position(1, column));
    }

    @Test
    @DisplayName("FA-11.2: The path length is counted around corners")
    void pathLengthAroundCorners() {
        // 0/0 -> 0/1 -> 1/1 -> 1/2
        assertPathLength(3, board(L_CURVE), TOP_LEFT, new Position(1, 2));
    }

    @ParameterizedTest(name = "0/0 to {0}/{1}: {2}")
    @CsvSource({
            // Clockwise along the ring; the other way always takes (8 - length) steps.
            "0, 1, 1",
            "0, 2, 2",
            "1, 2, 3",
            "2, 2, 4",
            "2, 1, 3",
            "2, 0, 2",
            "1, 0, 1"})
    @DisplayName("FA-11.2: The shorter of two paths counts")
    void shorterOfTwoPathsCounts(int row, int column, int expectedLength) {
        assertPathLength(expectedLength, board(RING_AROUND_CENTRE),
                TOP_LEFT, new Position(row, column));
    }

    @Test
    @DisplayName("FA-11.2: The path follows the corridors, not the direct distance")
    void pathLengthFollowsCorridors() {
        // 0/0 -> 1/0 -> 2/0 -> 3/0 -> 4/0 -> 4/1 -> 3/1 -> 3/2 -> 4/2 -> 4/3 -> 4/4 -> 4/5 -> 4/6
        // The direct distance would be 10, the way along the large loop is longer than 12.
        assertPathLength(12, board(COMPLEX), TOP_LEFT, new Position(4, 6));
    }

    @Test
    @DisplayName("FA-11.2: There is no path through a passage open on one side only")
    void noPathThroughOneSidedPassage() {
        Board board = board(RING_AROUND_CENTRE);

        assertEquals(Optional.empty(), board.shortestPathLength(TOP_LEFT, CENTRE_OF_3X3));
        assertEquals(Optional.empty(), board.shortestPathLength(CENTRE_OF_3X3, TOP_LEFT));
    }

    @Test
    @DisplayName("FA-11.2: A path exists exactly for reachable fields and is equally long both ways")
    void pathLengthIsConsistentWithReachability() {
        Board board = board(COMPLEX);

        for (Position from : allPositions(board)) {
            Set<Position> reachable = board.reachablePositions(from);
            for (Position to : allPositions(board)) {
                Optional<Integer> length = board.shortestPathLength(from, to);
                assertEquals(reachable.contains(to), length.isPresent(),
                        "Path from " + from + " to " + to);
                assertEquals(length, board.shortestPathLength(to, from),
                        "Way back from " + to + " to " + from);
            }
        }
    }

    @Test
    @DisplayName("FA-11.2: shortestPathLength rejects null for both parameters")
    void shortestPathLengthRejectsNull() {
        Board board = board(RING_AROUND_CENTRE);

        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(null, TOP_LEFT));
        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(TOP_LEFT, null));
        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(null, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("positionsOutside5x7")
    @DisplayName("FA-11.2: shortestPathLength rejects positions outside the board")
    void shortestPathLengthRejectsPositionsOutsideBoard(Position outside) {
        Board board = board(FULLY_CONNECTED_5X7);

        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(outside, TOP_LEFT));
        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(TOP_LEFT, outside));
        // Equal positions must not bypass the check.
        assertThrows(IllegalArgumentException.class,
                () -> board.shortestPathLength(outside, outside));
    }

    // --------------------------------------------------------- argument sources

    private static Stream<Position> positionsOf3x3() {
        return allPositions(board(ALL_ISOLATED)).stream();
    }

    private static Stream<Position> positionsOutside5x7() {
        return Stream.of(
                new Position(5, 0),   // first row below the board
                new Position(0, 7),   // first column right of the board
                new Position(5, 7),
                new Position(6, 4));  // would be inside if rows and columns were swapped
    }

    // ----------------------------------------------------------------- helpers

    /** Asserts that each position of the group reaches exactly the whole group. */
    private static void assertReachableFromEachOther(Set<Position> group, Board board) {
        for (Position start : group) {
            assertEquals(group, board.reachablePositions(start), "Reachable from " + start);
        }
    }

    /** Asserts the path length in both directions. */
    private static void assertPathLength(int expected, Board board, Position from, Position to) {
        assertEquals(Optional.of(expected), board.shortestPathLength(from, to));
        assertEquals(Optional.of(expected), board.shortestPathLength(to, from));
    }

    private static Board board(String... drawing) {
        return Board.of(tiles(drawing), tile('│'));
    }

    private static List<List<Tile>> tiles(String... drawing) {
        List<List<Tile>> tiles = new ArrayList<>();
        for (String line : drawing) {
            tiles.add(line.chars().mapToObj(symbol -> tile((char) symbol)).toList());
        }
        return tiles;
    }

    private static Tile tile(char symbol) {
        List<Direction> entrances = switch (symbol) {
            case '│' -> List.of(Direction.UP, Direction.DOWN);
            case '─' -> List.of(Direction.LEFT, Direction.RIGHT);
            case '└' -> List.of(Direction.UP, Direction.RIGHT);
            case '┌' -> List.of(Direction.RIGHT, Direction.DOWN);
            case '┐' -> List.of(Direction.DOWN, Direction.LEFT);
            case '┘' -> List.of(Direction.LEFT, Direction.UP);
            case '├' -> List.of(Direction.UP, Direction.RIGHT, Direction.DOWN);
            case '┬' -> List.of(Direction.RIGHT, Direction.DOWN, Direction.LEFT);
            case '┤' -> List.of(Direction.DOWN, Direction.LEFT, Direction.UP);
            case '┴' -> List.of(Direction.LEFT, Direction.UP, Direction.RIGHT);
            case '┼' -> List.of(Direction.UP, Direction.RIGHT, Direction.DOWN, Direction.LEFT);
            default -> throw new IllegalArgumentException("Unknown tile symbol: " + symbol);
        };
        return new Tile(entrances, Rotation.ROTATION_0, null, null, false);
    }

    /** Reads the positions marked with '#' from a mask. */
    private static Set<Position> positions(String... mask) {
        Set<Position> positions = new HashSet<>();
        for (int row = 0; row < mask.length; row++) {
            for (int column = 0; column < mask[row].length(); column++) {
                if (mask[row].charAt(column) == REACHABLE) {
                    positions.add(new Position(row, column));
                }
            }
        }
        return positions;
    }

    private static Set<Position> allPositions(Board board) {
        Set<Position> positions = new HashSet<>();
        for (int row = 0; row < board.getRows(); row++) {
            for (int column = 0; column < board.getCols(); column++) {
                positions.add(new Position(row, column));
            }
        }
        return positions;
    }
}
