package edu.mci.labgroup3.common.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Direction {
    LEFT("LEFT"),
    UP("UP"),
    RIGHT("RIGHT"),
    DOWN("DOWN");

    private final String code;

    Direction(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return this.code;
    }
}
