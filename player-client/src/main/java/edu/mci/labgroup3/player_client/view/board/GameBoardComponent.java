package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@StyleSheet("context://labyrinth/game-board.css")
public class GameBoardComponent extends Div {

    private final Consumer<InsertPosition> insertHandler;
    private final Consumer<Coordinates> moveHandler;
    private final List<TileComponent> tiles = new ArrayList<>();
    private final Map<InsertPosition, Button> insertButtons = new HashMap<>();
    private int rows;
    private int cols;

    public GameBoardComponent(Consumer<InsertPosition> insertHandler, Consumer<Coordinates> moveHandler) {
        this.insertHandler = insertHandler;
        this.moveHandler = moveHandler;
        addClassName("lab-board");
        getElement().setAttribute("role", "group");
        getElement().setAttribute("aria-label", getTranslation("game-board-view.board"));
    }

    public void update(BoardModel board) {
        if (board.rows() != rows || board.cols() != cols) {
            createGrid(board.rows(), board.cols());
        }
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Coordinates position = new Coordinates(row, col);
                tiles.get(row * cols + col).update(board.tileAt(position), board.pawnsAt(position),
                        board.homesAt(position), board.canMoveTo(position));
            }
        }
        insertButtons.forEach((position, button) -> {
            button.setVisible(board.canPush());
            button.setEnabled(board.canPushAt(position));
        });
    }

    private void createGrid(int newRows, int newCols) {
        rows = newRows;
        cols = newCols;
        removeAll();
        tiles.clear();
        insertButtons.clear();
        getStyle().set("--lab-rows", String.valueOf(rows));
        getStyle().set("--lab-cols", String.valueOf(cols));

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Coordinates position = new Coordinates(row, col);
                TileComponent tile = new TileComponent(
                        getTranslation("game-board-view.position", row + 1, col + 1),
                        () -> moveHandler.accept(position));
                tile.getStyle().set("grid-area", gridArea(row + 2, col + 2));
                tiles.add(tile);
                add(tile);
            }
        }
        InsertPosition.all(rows, cols).forEach(position -> {
            Button button = createInsertButton(position);
            insertButtons.put(position, button);
            add(button);
        });
    }

    private Button createInsertButton(InsertPosition position) {
        String label = getTranslation("game-board-view.insert." + position.direction().name(), position.line() + 1);
        Button button = new Button(arrow(position.direction()).create(), _ -> insertHandler.accept(position));
        button.addClassName("lab-insert");
        button.setAriaLabel(label);
        button.setTooltipText(label);

        int row = position.position().getRow() + 2;
        int col = position.position().getColumn() + 2;
        button.getStyle().set("grid-area", switch (position.direction()) {
            case RIGHT -> gridArea(row, 1);
            case LEFT -> gridArea(row, cols + 2);
            case DOWN -> gridArea(1, col);
            case UP -> gridArea(rows + 2, col);
        });
        return button;
    }

    private static VaadinIcon arrow(Direction direction) {
        return switch (direction) {
            case UP -> VaadinIcon.ARROW_UP;
            case RIGHT -> VaadinIcon.ARROW_RIGHT;
            case DOWN -> VaadinIcon.ARROW_DOWN;
            case LEFT -> VaadinIcon.ARROW_LEFT;
        };
    }

    private static String gridArea(int row, int col) {
        return row + " / " + col;
    }
}