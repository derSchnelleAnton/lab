package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

class TileTest {

    private static final List<Direction> STRAIGHT = List.of(Direction.UP, Direction.DOWN);
    private static final Treasure TREASURE = new Treasure(0, "Owl");
    private static final Treasure NO_TREASURE = null;
    private static final Bonus NO_BONUS = null;

    // --- entrances ---

    static Stream<List<Direction>> validEntrances() {
        return Stream.of(
            List.of(Direction.UP, Direction.DOWN),
            List.of(Direction.UP, Direction.RIGHT),
            List.of(Direction.LEFT, Direction.UP, Direction.RIGHT),
            List.of(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validEntrances")
    @DisplayName("FA-08: tile accepts unique entrances")
    void acceptsUniqueEntrances(List<Direction> entrances) {
        Tile tile = new Tile(entrances, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false);

        assertEquals(entrances.size(), tile.getEntrances().size());
        assertEquals(Set.copyOf(entrances), Set.copyOf(tile.getEntrances()));
    }

    static Stream<List<Direction>> duplicateEntrances() {
        return Stream.of(
            List.of(Direction.UP, Direction.UP),
            List.of(Direction.LEFT, Direction.RIGHT, Direction.LEFT)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicateEntrances")
    @DisplayName("FA-08: tile rejects duplicate entrances")
    void rejectsDuplicateEntrances(List<Direction> entrances) {
        assertThrows(IllegalArgumentException.class,
            () -> new Tile(entrances, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false));
    }

    @Test
    @DisplayName("FA-08: tile rejects null entrances")
    void rejectsNullEntrances() {
        assertThrows(IllegalArgumentException.class,
            () -> new Tile(null, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false));
    }

    static Stream<List<Direction>> tooFewEntrances() {
        return Stream.of(
            List.of(),
            List.of(Direction.UP)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tooFewEntrances")
    @DisplayName("FA-08: tile rejects fewer than two entrances")
    void rejectsTooFewEntrances(List<Direction> entrances) {
        assertThrows(IllegalArgumentException.class,
            () -> new Tile(entrances, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false));
    }

    // --- immutability ---

    @Test
    @DisplayName("FA-08: changing the input list does not change the tile")
    void isNotAffectedByChangesToInputList() {
        List<Direction> input = new ArrayList<>(STRAIGHT);
        Tile tile = new Tile(input, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false);

        input.add(Direction.LEFT);

        assertEquals(Set.copyOf(STRAIGHT), Set.copyOf(tile.getEntrances()));
    }

    @Test
    @DisplayName("FA-08: entrances of a tile cannot be modified")
    void exposesUnmodifiableEntrances() {
        Tile tile = new Tile(STRAIGHT, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false);

        assertThrows(UnsupportedOperationException.class,
            () -> tile.getEntrances().add(Direction.LEFT));
    }

    // --- rotation ---

    @ParameterizedTest(name = "rotation {0}")
    @ValueSource(ints = {0, 1, 2, 3})
    @DisplayName("FA-08: tile keeps a rotation from 0 to 3")
    void keepsValidRotation(int quarterTurns) {
        Tile tile = new Tile(STRAIGHT, Rotation.fromQuarterTurns(quarterTurns), NO_TREASURE, NO_BONUS, false);

        assertEquals(quarterTurns, tile.getRotation().getQuarterTurns());
    }

    @Test
    @DisplayName("FA-08: tile rejects null rotation")
    void rejectsNullRotation() {
        assertThrows(IllegalArgumentException.class,
            () -> new Tile(STRAIGHT, null, NO_TREASURE, NO_BONUS, false));
    }

    // --- isFixed ---

    @ParameterizedTest(name = "isFixed = {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("FA-08: tile keeps its isFixed flag")
    void keepsFixedFlag(boolean isFixed) {
        Tile tile = new Tile(STRAIGHT, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, isFixed);

        assertEquals(isFixed, tile.isFixed());
    }

    // --- treasure and bonus ---

    @Test
    @DisplayName("FA-08: tile may carry neither treasure nor bonus")
    void acceptsNeitherTreasureNorBonus() {
        Tile tile = new Tile(STRAIGHT, Rotation.ROTATION_0, NO_TREASURE, NO_BONUS, false);

        assertTrue(tile.getTreasure().isEmpty());
        assertTrue(tile.getBonus().isEmpty());
    }

    @Test
    @DisplayName("FA-08: tile may carry only a treasure")
    void acceptsOnlyTreasure() {
        Tile tile = new Tile(STRAIGHT, Rotation.ROTATION_0, TREASURE, NO_BONUS, false);

        assertEquals(Optional.of(TREASURE), tile.getTreasure());
        assertTrue(tile.getBonus().isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(BonusType.class)
    @DisplayName("FA-08: tile may carry only a bonus")
    void acceptsOnlyBonus(BonusType bonus) {
        Tile tile = new Tile(STRAIGHT, Rotation.ROTATION_0, NO_TREASURE, new Bonus(bonus), false);

        assertEquals(Optional.of(new Bonus(bonus)), tile.getBonus());
        assertTrue(tile.getTreasure().isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(BonusType.class)
    @DisplayName("FA-08: tile rejects treasure and bonus at the same time")
    void rejectsTreasureTogetherWithBonus(BonusType bonus) {
        assertThrows(IllegalArgumentException.class,
            () -> new Tile(STRAIGHT, Rotation.ROTATION_0, TREASURE, new Bonus(bonus), false));
    }
}
