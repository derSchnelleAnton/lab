package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import edu.mci.labgroup3.common.model.Rotation;

import java.util.List;

public class SpareTileComponent extends Div {

    private final TileComponent tile = new TileComponent(getTranslation("game-board-view.spare-tile"));
    private final Button rotateButton = new Button(
            getTranslation("game-board-view.rotate"), VaadinIcon.ROTATE_RIGHT.create(), _ -> rotate());

    private TileModel serverTile;
    private TileModel shownTile;
    private boolean rotatable;

    public SpareTileComponent() {
        addClassName("lab-spare");
        tile.addClickListener(_ -> rotate());
        rotateButton.setEnabled(false);
        add(tile, rotateButton);
    }

    public void update(TileModel newServerTile, boolean rotatable) {
        if (!rotatable || !newServerTile.equals(serverTile)) {
            shownTile = newServerTile;
        }
        serverTile = newServerTile;
        this.rotatable = rotatable;
        rotateButton.setEnabled(rotatable);
        setClassName("lab-spare--rotatable", rotatable);
        showTile();
    }
    
    public Rotation getRotation() {
        return shownTile.rotation();
    }

    private void rotate() {
        if (rotatable) {
            shownTile = shownTile.rotateClockwise();
            showTile();
        }
    }

    private void showTile() {
        tile.update(shownTile, List.of(), List.of(), false);
    }
}