package edu.mci.labgroup3.common.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;

/**
 * Domain representation of the labyrinth board.
 * Created via {@link #createInitial(int, int)}; mutated by push and move operations.
 */
public class Board {

    private static final int MIN_DIMENSION = 3;
    private static final int MAX_DIMENSION = 15;

    private final int rows;
    private final int cols;
    private final List<List<Tile>> tiles;
    private final Tile spareTile;
    private Push lastPush;

    private Board(int rows, int cols, List<List<Tile>> tiles, Tile spareTile) {
        this.rows = rows;
        this.cols = cols;
        this.tiles = tiles;
        this.spareTile = spareTile;
        this.lastPush = null;
    }

    /**
     * Creates a valid initial board with the given odd dimensions (3–15).
     * Corner tiles are L-shaped, other fixed tiles are T-shaped,
     * mobile tiles vary. No lastPush is set.
     */
    public static Board createInitial(int rows, int cols) {
        validateDimension(rows);
        validateDimension(cols);
        List<List<Tile>> tiles = buildMatrix(rows, cols);
        Tile spare = new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, null, null, false);
        return new Board(rows, cols, tiles, spare);
    }

    private static void validateDimension(int dim) {
        if (dim < MIN_DIMENSION || dim > MAX_DIMENSION || dim % 2 == 0) {
            throw new IllegalArgumentException(
                    "Board dimension must be odd and between "
                    + MIN_DIMENSION + " and " + MAX_DIMENSION + ", got: " + dim);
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
            entrances = List.of(Direction.UP, Direction.LEFT, Direction.RIGHT);
        }
        return new Tile(entrances, Rotation.ROTATION_0, null, null, true);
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
