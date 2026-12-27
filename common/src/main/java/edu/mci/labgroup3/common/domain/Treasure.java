package edu.mci.labgroup3.common.domain;

/**
 * Immutable domain representation of a treasure card.
 *
 * @param id   treasure id from 0 to 23
 * @param name human-readable label, never null
 */
public record Treasure(int id, String name) {

    private static final int MIN_ID = 0;
    private static final int MAX_ID = 23;

    /**
     * @throws IllegalArgumentException if id is outside 0 to 23 or name is null
     */
    public Treasure {
        if (id < MIN_ID || id > MAX_ID) {
            throw new IllegalArgumentException(
                    "Treasure id must be between " + MIN_ID + " and " + MAX_ID + ", got: " + id);
        }
        if (name == null) {
            throw new IllegalArgumentException("Treasure name must not be null");
        }
    }
}
