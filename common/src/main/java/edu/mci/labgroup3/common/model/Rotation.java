package edu.mci.labgroup3.common.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Rotation {
    ROTATION_0(0),
    ROTATION_90(1),
    ROTATION_180(2),
    ROTATION_270(3);

    private final int quarterTurns;

    Rotation(int quarterTurns) {
        this.quarterTurns = quarterTurns;
    }

    @JsonValue
    public int getQuarterTurns() {
        return quarterTurns;
    }

    @JsonCreator
    public static Rotation fromQuarterTurns(int quarterTurns) {
        for (Rotation rotation : values()) {
            if (rotation.quarterTurns == quarterTurns) {
                return rotation;
            }
        }
        throw new IllegalArgumentException("Unknown rotation: " + quarterTurns);
    }

    public int getDegrees() {
        return quarterTurns * 90;
    }
}
