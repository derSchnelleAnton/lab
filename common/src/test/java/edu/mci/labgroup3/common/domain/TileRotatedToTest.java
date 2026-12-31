package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

class TileRotatedToTest {

    private static final List<Direction> STRAIGHT = List.of(Direction.UP, Direction.DOWN);
    private static final List<Direction> L_SHAPE = List.of(Direction.UP, Direction.RIGHT);
    private static final List<Direction> T_SHAPE =
            List.of(Direction.UP, Direction.RIGHT, Direction.DOWN);

    @ParameterizedTest(name = "{0} to {1}")
    @MethodSource("rotatedEntrances")
    @DisplayName("FA-11.1: rotatedTo turns the entrances clockwise to the target rotation")
    void rotatedToTurnsEntrancesClockwise(List<Direction> entrances, Rotation target,
                                          Set<Direction> expected) {
        Tile rotated = plainTile(entrances, Rotation.ROTATION_0).rotatedTo(target);

        assertEquals(expected, Set.copyOf(rotated.getEntrances()));
        assertEquals(entrances.size(), rotated.getEntrances().size());
        assertEquals(target, rotated.getRotation());
    }

    private static Stream<Arguments> rotatedEntrances() {
        return Stream.of(
                Arguments.of(STRAIGHT, Rotation.ROTATION_0, Set.of(Direction.UP, Direction.DOWN)),
                Arguments.of(STRAIGHT, Rotation.ROTATION_90, Set.of(Direction.LEFT, Direction.RIGHT)),
                Arguments.of(STRAIGHT, Rotation.ROTATION_180, Set.of(Direction.UP, Direction.DOWN)),
                Arguments.of(STRAIGHT, Rotation.ROTATION_270, Set.of(Direction.LEFT, Direction.RIGHT)),
                Arguments.of(L_SHAPE, Rotation.ROTATION_0, Set.of(Direction.UP, Direction.RIGHT)),
                Arguments.of(L_SHAPE, Rotation.ROTATION_90, Set.of(Direction.RIGHT, Direction.DOWN)),
                Arguments.of(L_SHAPE, Rotation.ROTATION_180, Set.of(Direction.DOWN, Direction.LEFT)),
                Arguments.of(L_SHAPE, Rotation.ROTATION_270, Set.of(Direction.LEFT, Direction.UP)),
                Arguments.of(T_SHAPE, Rotation.ROTATION_0,
                        Set.of(Direction.UP, Direction.RIGHT, Direction.DOWN)),
                Arguments.of(T_SHAPE, Rotation.ROTATION_90,
                        Set.of(Direction.RIGHT, Direction.DOWN, Direction.LEFT)),
                Arguments.of(T_SHAPE, Rotation.ROTATION_180,
                        Set.of(Direction.DOWN, Direction.LEFT, Direction.UP)),
                Arguments.of(T_SHAPE, Rotation.ROTATION_270,
                        Set.of(Direction.LEFT, Direction.UP, Direction.RIGHT)));
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo turns only by the difference to the current rotation")
    void rotatedToTurnsByDifferenceToCurrentRotation() {
        Tile rotated = plainTile(L_SHAPE, Rotation.ROTATION_90).rotatedTo(Rotation.ROTATION_270);

        assertEquals(Set.of(Direction.DOWN, Direction.LEFT), Set.copyOf(rotated.getEntrances()));
        assertEquals(Rotation.ROTATION_270, rotated.getRotation());
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo handles a target smaller than the current rotation")
    void rotatedToWrapsAroundForSmallerTarget() {
        // From 270 to 0 degrees is one clockwise quarter turn.
        Tile rotated = plainTile(L_SHAPE, Rotation.ROTATION_270).rotatedTo(Rotation.ROTATION_0);

        assertEquals(Set.of(Direction.RIGHT, Direction.DOWN), Set.copyOf(rotated.getEntrances()));
        assertEquals(Rotation.ROTATION_0, rotated.getRotation());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Rotation.class)
    @DisplayName("FA-11.1: rotatedTo the current rotation keeps the entrances")
    void rotatedToSameRotationKeepsEntrances(Rotation rotation) {
        Tile rotated = plainTile(L_SHAPE, rotation).rotatedTo(rotation);

        assertEquals(Set.copyOf(L_SHAPE), Set.copyOf(rotated.getEntrances()));
        assertEquals(rotation, rotated.getRotation());
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo keeps the treasure")
    void rotatedToKeepsTreasure() {
        Treasure treasure = new Treasure(0, "Owl");
        Tile tile = new Tile(L_SHAPE, Rotation.ROTATION_0, treasure, null, false);

        Tile rotated = tile.rotatedTo(Rotation.ROTATION_90);

        assertEquals(Optional.of(treasure), rotated.getTreasure());
        assertEquals(Optional.empty(), rotated.getBonus());
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo keeps the bonus")
    void rotatedToKeepsBonus() {
        Bonus bonus = new Bonus(BonusType.values()[0]);
        Tile tile = new Tile(L_SHAPE, Rotation.ROTATION_0, null, bonus, false);

        Tile rotated = tile.rotatedTo(Rotation.ROTATION_90);

        assertEquals(Optional.of(bonus), rotated.getBonus());
        assertEquals(Optional.empty(), rotated.getTreasure());
    }

    @ParameterizedTest(name = "isFixed = {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("FA-11.1: rotatedTo keeps the fixed state")
    void rotatedToKeepsFixedState(boolean isFixed) {
        Tile tile = new Tile(L_SHAPE, Rotation.ROTATION_0, null, null, isFixed);

        assertEquals(isFixed, tile.rotatedTo(Rotation.ROTATION_90).isFixed());
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo returns a new tile and leaves the original unchanged")
    void rotatedToLeavesOriginalUnchanged() {
        Tile original = plainTile(L_SHAPE, Rotation.ROTATION_0);

        Tile rotated = original.rotatedTo(Rotation.ROTATION_90);

        assertNotSame(original, rotated);
        assertEquals(L_SHAPE, original.getEntrances());
        assertEquals(Rotation.ROTATION_0, original.getRotation());
    }

    @Test
    @DisplayName("FA-11.1: rotatedTo rejects a null target")
    void rotatedToRejectsNull() {
        Tile tile = plainTile(L_SHAPE, Rotation.ROTATION_0);

        assertThrows(IllegalArgumentException.class, () -> tile.rotatedTo(null));
    }

    private static Tile plainTile(List<Direction> entrances, Rotation rotation) {
        return new Tile(entrances, rotation, null, null, false);
    }
}
