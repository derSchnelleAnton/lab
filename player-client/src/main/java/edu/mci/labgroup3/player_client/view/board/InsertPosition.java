package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

import java.util.ArrayList;
import java.util.List;

public record InsertPosition(Coordinates position, Direction direction) {

    public static List<InsertPosition> all(int rows, int cols) {
        List<InsertPosition> positions = new ArrayList<>();
        for (int row = 1; row < rows; row += 2) {
            positions.add(new InsertPosition(new Coordinates(row, 0), Direction.RIGHT));
            positions.add(new InsertPosition(new Coordinates(row, cols - 1), Direction.LEFT));
        }
        for (int col = 1; col < cols; col += 2) {
            positions.add(new InsertPosition(new Coordinates(0, col), Direction.DOWN));
            positions.add(new InsertPosition(new Coordinates(rows - 1, col), Direction.UP));
        }
        return positions;
    }

    public boolean isReverseOf(InsertPosition other) {
        return isHorizontal() == other.isHorizontal()
                && line() == other.line()
                && direction != other.direction;
    }

    private boolean isHorizontal() {
        return direction == Direction.LEFT || direction == Direction.RIGHT;
    }

    public int line() {
        return isHorizontal() ? position.getRow() : position.getColumn();
    }
}