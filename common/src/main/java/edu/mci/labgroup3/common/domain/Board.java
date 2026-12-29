package edu.mci.labgroup3.common.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Domain representation of the labyrinth board.
 * Immutable; created via {@link #createInitial(int, int)}.
 */
public final class Board {

    private static final int MIN_DIMENSION = 3;
    // Our own limit: the protocol's BoardDimension has no upper bound, so do not apply
    // this check to boards received from other servers.
    private static final int MAX_DIMENSION = 15;

    private final int rows;
    private final int cols;
    private final List<List<Tile>> tiles;
    private final Tile spareTile;
    private final Push lastPush;

    private Board(int rows, int cols, List<List<Tile>> tiles, Tile spareTile, Push lastPush) {
        this.rows = rows;
        this.cols = cols;
        this.tiles = tiles;
        this.spareTile = spareTile;
        this.lastPush = lastPush;
    }

    /**
     * Creates a valid initial board with the given odd dimensions (3–15).
     * Corner tiles are L-shaped, other fixed tiles are T-shaped,
     * mobile tiles vary. No lastPush is set.
     *
     * @param rows number of rows, odd and between 3 and 15
     * @param cols number of columns, odd and between 3 and 15
     * @return a new board in its start state
     * @throws IllegalArgumentException if rows or cols is even or outside 3 to 15
     */
    public static Board createInitial(int rows, int cols) {
        validateDimension(rows);
        validateDimension(cols);
        List<List<Tile>> tiles = buildMatrix(rows, cols);
        Tile spare = new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, null, null, false);
        return new Board(rows, cols, tiles, spare, null);
    }

    /**
     * Pushes the spare tile into the board and returns the resulting board.
     * The spare tile is first turned to {@code push.rotation()}, then inserted at the edge.
     * All tiles of the line move by one; the tile at the opposite edge becomes the new spare
     * tile. This board stays unchanged.
     *
     * @param push the push to apply; its insertion position must lie on the edge matching its
     *             direction, its line must be an odd inner line, and it must not directly
     *             reverse the last push
     * @return a new board with the push applied and {@code push} as its last push
     * @throws IllegalArgumentException if the push is null or violates one of the rules above
     */
    public Board push(Push push) {
        validatePush(push);
        int stepRow = rowStep(push.direction());
        int stepCol = colStep(push.direction());
        int lineLength = isHorizontal(push.direction()) ? cols : rows;

        List<List<Tile>> shifted = new ArrayList<>();
        for (List<Tile> row : tiles) {
            shifted.add(new ArrayList<>(row));
        }
        for (int i = lineLength - 1; i > 0; i--) {
            Tile moved = tiles.get(push.rowIndex() + (i - 1) * stepRow)
                    .get(push.columnIndex() + (i - 1) * stepCol);
            shifted.get(push.rowIndex() + i * stepRow).set(push.columnIndex() + i * stepCol, moved);
        }
        shifted.get(push.rowIndex()).set(push.columnIndex(), spareTile.rotatedTo(push.rotation()));
        Tile pushedOut = tiles.get(push.rowIndex() + (lineLength - 1) * stepRow)
                .get(push.columnIndex() + (lineLength - 1) * stepCol);

        List<List<Tile>> result = shifted.stream().map(List::copyOf).toList();
        return new Board(rows, cols, result, pushedOut, push);
    }

    private void validatePush(Push push) {
        if (push == null) {
            throw new IllegalArgumentException("Push must not be null");
        }
        if (!isOnMatchingEdge(push)) {
            throw new IllegalArgumentException(
                    "Insertion position does not match direction " + push.direction() + ": " + push);
        }
        int line = lineIndex(push);
        int lineCount = isHorizontal(push.direction()) ? rows : cols;
        if (line >= lineCount || isEven(line)) {
            throw new IllegalArgumentException(
                    "Only odd lines inside the board can be pushed, got: " + line);
        }
        if (lastPush != null && lastPush.direction() == opposite(push.direction())
                && lineIndex(lastPush) == line) {
            throw new IllegalArgumentException("A push must not directly reverse the last push");
        }
    }

    private boolean isOnMatchingEdge(Push push) {
        return switch (push.direction()) {
            case RIGHT -> push.columnIndex() == 0;
            case LEFT -> push.columnIndex() == cols - 1;
            case DOWN -> push.rowIndex() == 0;
            case UP -> push.rowIndex() == rows - 1;
        };
    }

    /** The row for horizontal pushes, the column for vertical pushes. */
    private static int lineIndex(Push push) {
        return isHorizontal(push.direction()) ? push.rowIndex() : push.columnIndex();
    }

    private static boolean isHorizontal(Direction direction) {
        return direction == Direction.LEFT || direction == Direction.RIGHT;
    }

    private static int rowStep(Direction direction) {
        return switch (direction) {
            case DOWN -> 1;
            case UP -> -1;
            case LEFT, RIGHT -> 0;
        };
    }

    private static int colStep(Direction direction) {
        return switch (direction) {
            case RIGHT -> 1;
            case LEFT -> -1;
            case UP, DOWN -> 0;
        };
    }

    private static Direction opposite(Direction direction) {
        return switch (direction) {
            case UP -> Direction.DOWN;
            case DOWN -> Direction.UP;
            case LEFT -> Direction.RIGHT;
            case RIGHT -> Direction.LEFT;
        };
    }

    /**
     * Creates a board from the given tiles. The board has no last push. Unlike
     * {@link #createInitial(int, int)} it has no upper dimension limit and does not check where
     * fixed tiles lie, so it can also represent boards received from other servers.
     * The given lists are copied; the tiles themselves are kept.
     *
     * @param tiles     the tile matrix {@code tiles[row][column]}, rectangular, odd dimensions of
     *                  at least 3
     * @param spareTile the spare tile
     * @return a new board
     * @throws IllegalArgumentException if an argument or a row or tile is null, the matrix is
     *                                  empty or not rectangular, or a dimension is even or below 3
     */
    public static Board of(List<List<Tile>> tiles, Tile spareTile) {
        if (tiles == null || spareTile == null) {
            throw new IllegalArgumentException("Tiles and spare tile must not be null");
        }
        if (tiles.isEmpty() || tiles.get(0) == null) {
            throw new IllegalArgumentException("A board needs at least one row");
        }
        int rows = tiles.size();
        int cols = tiles.get(0).size();
        List<List<Tile>> copy = new ArrayList<>();
        for (List<Tile> row : tiles) {
            if (row == null || row.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Rows and tiles must not be null");
            }
            if (row.size() != cols) {
                throw new IllegalArgumentException("All rows must have " + cols + " tiles");
            }
            copy.add(List.copyOf(row));
        }
        validateOddAndLargeEnough(rows);
        validateOddAndLargeEnough(cols);
        return new Board(rows, cols, List.copyOf(copy), spareTile, null);
    }

    /**
     * Returns all positions reachable from the start over open passages, including the start.
     * Two neighbouring fields are connected if both tiles have an entrance facing each other.
     * Figures and the spare tile are not considered.
     *
     * @param start the start position, inside the board
     * @return an unmodifiable set of reachable positions
     * @throws IllegalArgumentException if start is null or outside the board
     */
    public Set<Position> reachablePositions(Position start) {
        return Set.copyOf(distancesFrom(start).keySet());
    }

    /**
     * Returns the number of steps of the shortest path between two fields.
     *
     * @param from the start position, inside the board
     * @param to   the target position, inside the board
     * @return the step count, or empty if the target is not reachable
     * @throws IllegalArgumentException if a position is null or outside the board
     */
    public Optional<Integer> shortestPathLength(Position from, Position to) {
        Map<Position, Integer> distances = distancesFrom(from);
        validatePosition(to);
        return Optional.ofNullable(distances.get(to));
    }

    /** Breadth-first search; maps every reachable position to its distance from the start. */
    private Map<Position, Integer> distancesFrom(Position start) {
        validatePosition(start);
        Map<Position, Integer> distances = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        distances.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            for (Direction direction : Direction.values()) {
                Optional<Position> neighbour = neighbourInside(current, direction);
                if (neighbour.isPresent() && !distances.containsKey(neighbour.get())
                        && isConnected(current, neighbour.get(), direction)) {
                    distances.put(neighbour.get(), distances.get(current) + 1);
                    queue.add(neighbour.get());
                }
            }
        }
        return distances;
    }

    /** The neighbouring position in the given direction, empty if it lies outside the board. */
    private Optional<Position> neighbourInside(Position position, Direction direction) {
        int row = position.row() + rowStep(direction);
        int column = position.column() + colStep(direction);
        if (row < 0 || column < 0 || row >= rows || column >= cols) {
            return Optional.empty();
        }
        return Optional.of(new Position(row, column));
    }

    private boolean isInside(Position position) {
        return position.row() < rows && position.column() < cols;
    }

    private boolean isConnected(Position from, Position to, Direction direction) {
        return tileAt(from).getEntrances().contains(direction)
                && tileAt(to).getEntrances().contains(opposite(direction));
    }

    private Tile tileAt(Position position) {
        return tiles.get(position.row()).get(position.column());
    }

    private void validatePosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Position must not be null");
        }
        if (!isInside(position)) {
            throw new IllegalArgumentException(
                    "Position " + position + " is outside the " + rows + "x" + cols + " board");
        }
    }

    private static void validateDimension(int dim) {
        validateOddAndLargeEnough(dim);
        if (dim > MAX_DIMENSION) {
            throw new IllegalArgumentException(
                    "Board dimension must be odd and between "
                    + MIN_DIMENSION + " and " + MAX_DIMENSION + ", got: " + dim);
        }
    }

    private static void validateOddAndLargeEnough(int dim) {
        if (dim < MIN_DIMENSION || dim % 2 == 0) {
            throw new IllegalArgumentException(
                    "Board dimension must be odd and at least " + MIN_DIMENSION + ", got: " + dim);
        }
    }

    private static List<List<Tile>> buildMatrix(int rows, int cols) {
        List<List<Tile>> matrix = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            List<Tile> rowList = new ArrayList<>();
            for (int col = 0; col < cols; col++) {
                rowList.add(buildTile(row, col, rows, cols));
            }
            matrix.add(List.copyOf(rowList));
        }
        return List.copyOf(matrix);
    }

    private static Tile buildTile(int row, int col, int rows, int cols) {
        boolean isFixed = isEven(row) && isEven(col);

        if (isCorner(row, col, rows, cols)) {
            return cornerTile(row, col, rows, cols);
        }
        if (isFixed) {
            return tShapedTile(row, col, rows, cols);
        }
        return mobileTile(row, col);
    }

    private static boolean isCorner(int row, int col, int rows, int cols) {
        return (row == 0 || row == rows - 1) && (col == 0 || col == cols - 1);
    }

    /** L-shaped corner tile: two entrances pointing into the board interior. */
    private static Tile cornerTile(int row, int col, int rows, int cols) {
        Direction vertical = (row == 0) ? Direction.DOWN : Direction.UP;
        Direction horizontal = (col == 0) ? Direction.RIGHT : Direction.LEFT;
        return new Tile(List.of(vertical, horizontal), Rotation.ROTATION_0, null, null, true);
    }

    /** T-shaped fixed tile: three entrances, closed side toward the nearest board edge. */
    private static Tile tShapedTile(int row, int col, int rows, int cols) {
        List<Direction> entrances;
        if (row == 0) {
            entrances = List.of(Direction.DOWN, Direction.LEFT, Direction.RIGHT);
        } else if (row == rows - 1) {
            entrances = List.of(Direction.UP, Direction.LEFT, Direction.RIGHT);
        } else if (col == 0) {
            entrances = List.of(Direction.UP, Direction.DOWN, Direction.RIGHT);
        } else if (col == cols - 1) {
            entrances = List.of(Direction.UP, Direction.DOWN, Direction.LEFT);
        } else {
            entrances = innerEntrances(row, col);
        }
        return new Tile(entrances, Rotation.ROTATION_0, null, null, true);
    }

    /** Inner T-shaped tiles take turns in which side is closed. */
    private static List<Direction> innerEntrances(int row, int col) {
        Direction[] sides = Direction.values();
        // Fixed tiles are two fields apart, hence the halved indices.
        Direction closed = sides[(2 * (row / 2 - 1) + col / 2 - 1) % sides.length];
        return Arrays.stream(sides).filter(side -> side != closed).toList();
    }

    /** Mobile tiles vary by position to produce a mix of shapes. */
    private static Tile mobileTile(int row, int col) {
        int variant = (row + col) % 3;
        List<Direction> entrances = switch (variant) {
            case 0 -> List.of(Direction.UP, Direction.DOWN);
            case 1 -> List.of(Direction.LEFT, Direction.RIGHT);
            default -> List.of(Direction.UP, Direction.RIGHT);
        };
        return new Tile(entrances, Rotation.ROTATION_0, null, null, false);
    }

    private static boolean isEven(int index) {
        return index % 2 == 0;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public List<List<Tile>> getTiles() {
        return tiles;
    }

    public Tile getSpareTile() {
        return spareTile;
    }

    public Optional<Push> getLastPush() {
        return Optional.ofNullable(lastPush);
    }
}
