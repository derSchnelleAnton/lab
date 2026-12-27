package edu.mci.labgroup3.common.model;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RotationTest {

    @ParameterizedTest(name = "rotation {0}")
    @ValueSource(ints = {-1, 4})
    @DisplayName("FA-08: rotation outside 0 to 3 is rejected")
    void rejectsInvalidRotation(int quarterTurns) {
        assertThrows(IllegalArgumentException.class, () -> Rotation.fromQuarterTurns(quarterTurns));
    }
}
