package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import edu.mci.labgroup3.common.model.BonusType;

class BonusTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(BonusType.class)
    @DisplayName("FA-08: bonus keeps its type")
    void keepsType(BonusType type) {
        Bonus bonus = new Bonus(type);

        assertEquals(type, bonus.type());
    }

    @Test
    @DisplayName("FA-08: bonus rejects a null type")
    void rejectsNullType() {
        assertThrows(IllegalArgumentException.class, () -> new Bonus(null));
    }
}
