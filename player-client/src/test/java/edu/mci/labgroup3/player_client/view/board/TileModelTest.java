package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TileModelTest {

    // ---------- Rotation ----------

    @Test
    @DisplayName("rotating turns the openings, the image and the rotation by 90 degrees")
    void rotateClockwise_turnsOpeningsImageAndRotation() {
        TileModel rotated = corner(Rotation.ROTATION_0).rotateClockwise();

        assertThat(rotated.openings()).containsExactlyInAnyOrder(Direction.RIGHT, Direction.DOWN);
        assertThat(rotated.imagePath()).isEqualTo("labyrinth/tiles/ecke_090.svg");
        assertThat(rotated.rotation()).isEqualTo(Rotation.ROTATION_90);
    }

    @Test
    @DisplayName("the rotation starts again at 0 after 270 degrees")
    void rotateClockwise_after270Degrees_startsAgain() {
        TileModel rotated = corner(Rotation.ROTATION_270).rotateClockwise();

        assertThat(rotated.rotation()).isEqualTo(Rotation.ROTATION_0);
    }

    @Test
    @DisplayName("four rotations lead back to the original tile")
    void rotateClockwise_fourTimes_returnsOriginalTile() {
        TileModel tile = corner(Rotation.ROTATION_90);

        TileModel rotated = tile.rotateClockwise().rotateClockwise().rotateClockwise().rotateClockwise();

        assertThat(rotated).isEqualTo(tile);
    }

    // ---------- private helper methods ----------

    private static TileModel corner(Rotation rotation) {
        return new TileModel(Set.of(Direction.UP, Direction.RIGHT), rotation, null, null, false);
    }
}