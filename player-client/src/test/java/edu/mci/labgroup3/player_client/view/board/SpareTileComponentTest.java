package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SpareTileComponentTest {

    private static final TileModel CORNER =
            new TileModel(Set.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_0, null, null, false);
    private static final TileModel STRAIGHT =
            new TileModel(Set.of(Direction.UP, Direction.DOWN), Rotation.ROTATION_0, null, null, false);

    private final SpareTileComponent spareTile = new SpareTileComponent();

    @Test
    @DisplayName("rotates by clicking the button or the tile")
    void click_whileRotatable_rotatesTile() {
        spareTile.update(CORNER, true);

        click(child(Button.class));
        click(child(TileComponent.class));

        assertThat(spareTile.getRotation()).isEqualTo(Rotation.ROTATION_180);
    }

    @Test
    @DisplayName("does not rotate if it is not the push phase of the player")
    void click_whileNotRotatable_doesNothing() {
        spareTile.update(CORNER, false);

        click(child(TileComponent.class));

        assertThat(spareTile.getRotation()).isEqualTo(Rotation.ROTATION_0);
    }

    @Test
    @DisplayName("keeps the rotation if the server sends the same tile again")
    void update_withSameTile_keepsRotation() {
        spareTile.update(CORNER, true);
        click(child(TileComponent.class));

        spareTile.update(CORNER, true);

        assertThat(spareTile.getRotation()).isEqualTo(Rotation.ROTATION_90);
    }

    @Test
    @DisplayName("discards the rotation if there is a new spare tile")
    void update_withNewTile_discardsRotation() {
        spareTile.update(CORNER, true);
        click(child(TileComponent.class));

        spareTile.update(STRAIGHT, true);

        assertThat(spareTile.getRotation()).isEqualTo(Rotation.ROTATION_0);
    }

    // ---------- private helper methods ----------

    private Component child(Class<? extends Component> type) {
        return spareTile.getChildren().filter(type::isInstance).findFirst().orElseThrow();
    }

    private static void click(Component component) {
        ComponentUtil.fireEvent(component, new ClickEvent<>(component));
    }
}