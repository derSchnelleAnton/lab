package edu.mci.labgroup3.common.domain;

import edu.mci.labgroup3.common.model.BonusType;

/**
 * Immutable bonus lying on a tile.
 *
 * @param type the kind of bonus, never null
 */
public record Bonus(BonusType type) {

    /**
     * @throws IllegalArgumentException if type is null
     */
    public Bonus {
        if (type == null) {
            throw new IllegalArgumentException("Bonus type must not be null");
        }
    }
}
