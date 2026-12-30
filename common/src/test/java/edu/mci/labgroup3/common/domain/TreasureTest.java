package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TreasureTest {

    @ParameterizedTest(name = "id {0}")
    @ValueSource(ints = {0, 23})
    @DisplayName("FA-08: treasure accepts ids from 0 to 23")
    void acceptsIdWithinRange(int id) {
        Treasure treasure = new Treasure(id, "Owl");

        assertEquals(id, treasure.id());
        assertEquals("Owl", treasure.name());
    }

    @ParameterizedTest(name = "id {0}")
    @ValueSource(ints = {-1, 24})
    @DisplayName("FA-08: treasure rejects ids outside 0 to 23")
    void rejectsIdOutsideRange(int id) {
        assertThrows(IllegalArgumentException.class, () -> new Treasure(id, "Owl"));
    }

    @Test
    @DisplayName("FA-08: treasure rejects a null name")
    void rejectsNullName() {
        assertThrows(IllegalArgumentException.class, () -> new Treasure(0, null));
    }
}
