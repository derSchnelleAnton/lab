package edu.mci.labgroup3.common.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum GameState {
    UNKNOWN("UNKNOWN"),
    LOBBY("LOBBY"),
    RUNNING("RUNNING");

    private final String code;

    GameState(String code) {
        this.code = code;
    }

    @JsonValue 
    public String getCode() {
        return this.code;
    }
}
