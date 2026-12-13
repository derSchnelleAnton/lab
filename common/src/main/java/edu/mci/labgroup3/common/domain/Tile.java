package edu.mci.labgroup3.common.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Immutable domain tile. Holds the open sides (entrances), a rotation hint,
 * an optional treasure or bonus (never both), and whether the tile is fixed.
 */
public final class Tile {

    private final List<Direction> entrances;
    private final Rotation rotation;
    private final Treasure treasure;
    private final BonusType bonus;
    private final boolean fixed;

    /**
     * @param entrances unique open sides; duplicates are rejected
     * @param rotation  display-only value; entrances are authoritative
     * @param treasure  null if none
     * @param bonus     null if none; treasure and bonus are mutually exclusive
     * @param isFixed   true for tiles that cannot be pushed out of the board
     */
    public Tile(List<Direction> entrances, Rotation rotation,
                Treasure treasure, BonusType bonus, boolean isFixed) {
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

    public Optional<BonusType> getBonus() {
        return Optional.ofNullable(bonus);
    }
}
