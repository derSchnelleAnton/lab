package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TreasureCatalogTest {

    private static final int TREASURE_COUNT = 24;

    @Test
    @DisplayName("FA-10: The catalog contains 24 treasures with the ids 0 to 23 in order")
    void catalogContainsAllIdsInOrder() {
        List<Integer> expectedIds = IntStream.range(0, TREASURE_COUNT).boxed().toList();

        assertEquals(expectedIds, TreasureCatalog.all().stream().map(Treasure::id).toList());
    }

    @Test
    @DisplayName("FA-10: No treasure name is blank")
    void namesAreNotBlank() {
        for (Treasure treasure : TreasureCatalog.all()) {
            assertFalse(treasure.name().isBlank(), "Blank name for id " + treasure.id());
        }
    }

    @Test
    @DisplayName("FA-10: All treasure names are different")
    void namesAreUnique() {
        long distinctNames = TreasureCatalog.all().stream().map(Treasure::name).distinct().count();

        assertEquals(TREASURE_COUNT, distinctNames);
    }

    @Test
    @DisplayName("FA-10: The catalog cannot be modified")
    void catalogIsUnmodifiable() {
        List<Treasure> treasures = TreasureCatalog.all();
        Treasure other = new Treasure(0, "Other");

        assertThrows(UnsupportedOperationException.class, () -> treasures.set(0, other));
        assertThrows(UnsupportedOperationException.class, () -> treasures.add(other));
        assertThrows(UnsupportedOperationException.class, () -> treasures.remove(0));
    }
}
