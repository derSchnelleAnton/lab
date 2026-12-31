package edu.mci.labgroup3.common.domain;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The 24 treasures of the game. The protocol fixes only the ids (0 to 23), the names are ours.
 */
public final class TreasureCatalog {

    private static final List<String> NAMES = List.of(
            "Crown", "Ring", "Sword", "Key", "Book", "Candle",
            "Helmet", "Map", "Owl", "Spider", "Bat", "Dragon",
            "Ghost", "Rat", "Beetle", "Lizard", "Gem", "Chest",
            "Goblet", "Lamp", "Coins", "Skull", "Fairy", "Mouse");

    private static final List<Treasure> ALL = IntStream.range(0, NAMES.size())
            .mapToObj(id -> new Treasure(id, NAMES.get(id)))
            .toList();

    private TreasureCatalog() {
    }

    /**
     * Returns all treasures, ordered by id.
     *
     * @return an unmodifiable list of 24 treasures with the ids 0 to 23
     */
    public static List<Treasure> all() {
        return ALL;
    }
}
