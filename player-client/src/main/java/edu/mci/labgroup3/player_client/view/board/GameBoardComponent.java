package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

import java.util.ArrayList;
import java.util.List;

@StyleSheet("context://labyrinth/game-board.css")
public class GameBoardComponent extends Div {

    private final List<TileComponent> tiles = new ArrayList<>();
    private int rows;
    private int cols;

    public GameBoardComponent() {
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
                        board.homesAt(position), board.reachable().contains(position));
            }
        }
    }

    private void createGrid(int newRows, int newCols) {
        rows = newRows;
        cols = newCols;
        removeAll();
        tiles.clear();
        getStyle().set("--lab-rows", String.valueOf(rows));
        getStyle().set("--lab-cols", String.valueOf(cols));

        for (int row = 1; row <= rows; row++) {
            for (int col = 1; col <= cols; col++) {
                TileComponent tile = new TileComponent(getTranslation("game-board-view.position", row, col));
                tiles.add(tile);
                add(tile);
            }
        }
    }
}