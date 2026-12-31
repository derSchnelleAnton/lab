package edu.mci.labgroup3.common.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Immutable domain tile. Holds the open sides (entrances), a rotation hint,
 * an optional treasure or bonus (never both), and whether the tile is fixed.
 */
public final class Tile {

    private static final int MIN_ENTRANCES = 2;

    private final List<Direction> entrances;
    private final Rotation rotation;
    private final Treasure treasure;
    private final Bonus bonus;
    private final boolean fixed;

    /**
     * Creates a tile.
     *
     * @param entrances at least two unique open sides
     * @param rotation  display-only value; entrances are authoritative
     * @param treasure  null if none
     * @param bonus     null if none; treasure and bonus are mutually exclusive
     * @param isFixed   true for tiles that cannot be pushed out of the board
     * @throws IllegalArgumentException if entrances or rotation is null, if there are fewer than
     *                                  two or duplicate entrances, or if the tile has both a
     *                                  treasure and a bonus
     */
    public Tile(List<Direction> entrances, Rotation rotation,
                Treasure treasure, Bonus bonus, boolean isFixed) {
        if (entrances == null) {
            throw new IllegalArgumentException("Entrances must not be null");
        }
        if (rotation == null) {
            throw new IllegalArgumentException("Rotation must not be null");
        }
        if (entrances.size() < MIN_ENTRANCES) {
            throw new IllegalArgumentException(
                    "A tile needs at least " + MIN_ENTRANCES + " entrances, got: " + entrances);
        }
        if (new HashSet<>(entrances).size() != entrances.size()) {
            throw new IllegalArgumentException("Duplicate entrances: " + entrances);
        }
        if (treasure != null && bonus != null) {
            throw new IllegalArgumentException("A tile cannot carry both a treasure and a bonus");
        }
        this.entrances = List.copyOf(entrances);
        this.rotation = rotation;
        this.treasure = treasure;
        this.bonus = bonus;
        this.fixed = isFixed;
    }

    /**
     * Returns a copy of this tile turned clockwise to the given absolute rotation.
     * The entrances are turned by the difference between the target and the current rotation.
     *
     * @param target the absolute rotation of the returned tile
     * @return a new tile with turned entrances; treasure, bonus and fixed state are kept
     * @throws IllegalArgumentException if target is null
     */
    public Tile rotatedTo(Rotation target) {
        if (target == null) {
            throw new IllegalArgumentException("Target rotation must not be null");
        }
        int turns = Math.floorMod(
                target.getQuarterTurns() - rotation.getQuarterTurns(), Rotation.values().length);
        // Direction is declared in clockwise order, so a quarter turn moves one constant ahead.
        Direction[] clockwise = Direction.values();
        List<Direction> turned = entrances.stream()
                .map(direction -> clockwise[(direction.ordinal() + turns) % clockwise.length])
                .toList();
        return new Tile(turned, target, treasure, bonus, fixed);
    }

    public List<Direction> getEntrances() {
        return entrances;
    }

    public Rotation getRotation() {
        return rotation;
    }

    public boolean isFixed() {
        return fixed;
    }

    public Optional<Treasure> getTreasure() {
        return Optional.ofNullable(treasure);
    }

    public Optional<Bonus> getBonus() {
        return Optional.ofNullable(bonus);
    }
}
