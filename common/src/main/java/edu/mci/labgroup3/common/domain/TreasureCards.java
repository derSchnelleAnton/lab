package edu.mci.labgroup3.common.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable secret treasure cards of one player. The first card is the current one.
 */
public final class TreasureCards {

    private final List<Treasure> treasures;

    private TreasureCards(List<Treasure> treasures) {
        this.treasures = treasures;
    }

    /**
     * Creates treasure cards in the given order.
     *
     * @param treasures the cards, first is current; may be empty, must not contain duplicates
     *                  (by id)
     * @return the cards
     * @throws IllegalArgumentException if the list or a card is null or an id occurs twice
     */
    public static TreasureCards of(List<Treasure> treasures) {
        if (treasures == null) {
            throw new IllegalArgumentException("Treasures must not be null");
        }
        Set<Integer> ids = new HashSet<>();
        for (Treasure treasure : treasures) {
            if (treasure == null) {
                throw new IllegalArgumentException("A treasure card must not be null");
            }
            if (!ids.add(treasure.id())) {
                throw new IllegalArgumentException("Duplicate treasure id: " + treasure.id());
            }
        }
        return new TreasureCards(List.copyOf(treasures));
    }

    /**
     * Returns the current card.
     *
     * @return the first treasure, or empty if all cards are collected
     */
    public Optional<Treasure> current() {
        return treasures.stream().findFirst();
    }

    /**
     * Returns the number of cards still to collect, including the current one.
     *
     * @return the remaining card count
     */
    public int remainingCount() {
        return treasures.size();
    }

    /**
     * Returns these cards without the current one. This object stays unchanged.
     *
     * @return the remaining cards
     * @throws IllegalStateException if there are no cards left
     */
    public TreasureCards withoutCurrent() {
        if (treasures.isEmpty()) {
            throw new IllegalStateException("There is no current card to remove");
        }
        return new TreasureCards(treasures.subList(1, treasures.size()));
    }

    /**
     * Returns the cards in order, the current one first.
     *
     * @return an unmodifiable list
     */
    public List<Treasure> asList() {
        return treasures;
    }
}
