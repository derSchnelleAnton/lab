package edu.mci.labgroup3.common.domain.sprint1;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.RuleError;
import edu.mci.labgroup3.common.domain.sprint1.Model.Tile;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;

/**
 * The labyrinth with its spare tile. Implements FA-11.1 (pushing) and FA-11.2 (moving).
 * Every rejected action leaves the board and the players unchanged.
 */
public final class Board {

    private static final int MIN_DIMENSION = 3;
    private static final int MAX_DIMENSION = 15;

    private final Tile[][] grid;
    private Tile spare;
    private Push lastPush;

    /**
     * Creates a board.
     *
     * @param tiles tiles by row and column
     * @param spare tile outside of the board
     * @throws IllegalArgumentException if the tiles are no rectangle with odd side lengths from 3 to 15
     */
    public Board(Tile[][] tiles, Tile spare) {
        validateDimension(tiles.length);
        validateDimension(tiles[0].length);
        this.grid = new Tile[tiles.length][];
        for (int row = 0; row < tiles.length; row++) {
            if (tiles[row].length != tiles[0].length) {
                throw new IllegalArgumentException("All rows must have the same length");
            }
            this.grid[row] = tiles[row].clone();
        }
        this.spare = spare;
    }

    /**
     * Returns the number of rows.
     *
     * @return number of rows
     */
    public int rows() {
        return grid.length;
    }

    /**
     * Returns the number of columns.
     *
     * @return number of columns
     */
    public int cols() {
        return grid[0].length;
    }

    /**
     * Returns the tile at a position.
     *
     * @param position position on the board
     * @return the tile
     */
    public Tile tile(Position position) {
        return grid[position.row()][position.col()];
    }

    /**
     * Returns the tile that will be inserted next.
     *
     * @return the spare tile
     */
    public Tile spare() {
        return spare;
    }

    /**
     * Returns the most recent push.
     *
     * @return the last push or null if nothing has been pushed yet
     */
    public Push lastPush() {
        return lastPush;
    }

    /**
     * Returns an immutable copy of all tiles.
     *
     * @return tiles by row and column
     */
    public List<List<Tile>> snapshot() {
        return Arrays.stream(grid).map(List::of).toList();
    }

    /**
     * Checks whether a position lies on this board.
     *
     * @param position position to check
     * @return true if the position is on the board
     */
    public boolean isInside(Position position) {
        return position.row() >= 0 && position.row() < rows() && position.col() >= 0 && position.col() < cols();
    }

    /**
     * Checks whether another player's figure stands on a field.
     *
     * @param player  player who wants to enter the field
     * @param target  field to check
     * @param players all players
     * @return true if a figure other than the player's own stands there
     */
    public boolean isOccupiedByOther(Player player, Position target, Collection<Player> players) {
        return players.stream().anyMatch(other -> other != player && target.equals(other.position));
    }

    /**
     * Inserts the spare tile and shifts one line. Figures move along with their tiles; figures that are
     * pushed out re-enter on the inserted tile.
     *
     * @param push        insertion position, direction and orientation
     * @param players     all players whose figures may be moved
     * @param isFixedLine true if the PUSH_FIXED bonus is used, which shifts even instead of odd inner lines
     * @throws RuleError with INVALID_PUSH if the push is illegal or directly reverts the previous one
     */
    public void push(Push push, Collection<Player> players, boolean isFixedLine) {
        validatePush(push, isFixedLine);

        Direction direction = push.direction();
        Direction backwards = Model.getOpposite(direction);
        Position entry = new Position(push.row(), push.col());
        Position exit = isHorizontal(direction)
                ? new Position(push.row(), cols() - 1 - push.col())
                : new Position(rows() - 1 - push.row(), push.col());

        for (Player player : players) {
            if (player.position != null && isOnPushedLine(player.position, push)) {
                player.position = player.position.equals(exit) ? entry : player.position.getNeighbor(direction);
            }
        }

        Tile outgoing = tile(exit);
        for (Position target = exit; !target.equals(entry); target = target.getNeighbor(backwards)) {
            replaceTile(target, tile(target.getNeighbor(backwards)));
        }
        replaceTile(entry, spare.orient(push.rotation()));
        spare = outgoing.withFixed(false);
        lastPush = push;
    }

    /**
     * Calculates all fields that are connected to a start field by open passages.
     *
     * @param start field on the board
     * @return shortest distance in steps by reachable position, including the start with distance 0
     */
    public Map<Position, Integer> distances(Position start) {
        Map<Position, Integer> distances = new LinkedHashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        distances.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            for (Direction direction : tile(current).entrances()) {
                Position next = current.getNeighbor(direction);
                if (isInside(next) && !distances.containsKey(next)
                        && tile(next).entrances().contains(Model.getOpposite(direction))) {
                    distances.put(next, distances.get(current) + 1);
                    queue.add(next);
                }
            }
        }
        return distances;
    }

    /**
     * Moves a figure. Other figures may be passed but not displaced.
     *
     * @param player  player to move
     * @param target  destination
     * @param players all players
     * @return number of steps on the shortest path
     * @throws RuleError with TARGET_UNREACHABLE or POSITION_OCCUPIED if the move is illegal
     */
    public int move(Player player, Position target, Collection<Player> players) {
        Integer distance = distances(player.position).get(target);
        if (distance == null) {
            throw new RuleError(ErrorCode.TARGET_UNREACHABLE, "There is no open path to the target");
        }
        if (isOccupiedByOther(player, target, players)) {
            throw new RuleError(ErrorCode.POSITION_OCCUPIED, "Another figure stands on the target");
        }
        player.position = target;
        return distance;
    }

    private static void validateDimension(int dimension) {
        if (dimension < MIN_DIMENSION || dimension > MAX_DIMENSION || dimension % 2 == 0) {
            throw new IllegalArgumentException("Board dimension must be odd and between "
                    + MIN_DIMENSION + " and " + MAX_DIMENSION + ", got: " + dimension);
        }
    }

    private void validatePush(Push push, boolean isFixedLine) {
        if (push.direction() == null || !Tile.isValidRotation(push.rotation())) {
            throw new RuleError(ErrorCode.INVALID_PUSH, "Direction or rotation is invalid");
        }
        boolean isHorizontal = isHorizontal(push.direction());
        int line = isHorizontal ? push.row() : push.col();
        int lineCount = isHorizontal ? rows() : cols();
        int requiredRemainder = isFixedLine ? 0 : 1;
        if (line <= 0 || line >= lineCount - 1 || line % 2 != requiredRemainder) {
            throw new RuleError(ErrorCode.INVALID_PUSH, "This line cannot be pushed");
        }
        int edge = switch (push.direction()) {
            case RIGHT, DOWN -> 0;
            case LEFT -> cols() - 1;
            case UP -> rows() - 1;
        };
        if ((isHorizontal ? push.col() : push.row()) != edge) {
            throw new RuleError(ErrorCode.INVALID_PUSH, "The tile must be inserted at the edge it is pushed from");
        }
        if (lastPush != null && lastPush.direction() == Model.getOpposite(push.direction())
                && line == (isHorizontal ? lastPush.row() : lastPush.col())) {
            throw new RuleError(ErrorCode.INVALID_PUSH, "The previous push must not be reverted");
        }
    }

    private static boolean isHorizontal(Direction direction) {
        return direction == Direction.LEFT || direction == Direction.RIGHT;
    }

    private static boolean isOnPushedLine(Position position, Push push) {
        return isHorizontal(push.direction()) ? position.row() == push.row() : position.col() == push.col();
    }

    private void replaceTile(Position position, Tile tile) {
        // Being fixed is a property of the field: PUSH_FIXED moves the tiles, but not which lines are movable.
        grid[position.row()][position.col()] = tile.withFixed(tile(position).fixed());
    }
}
