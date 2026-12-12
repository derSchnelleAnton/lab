package edu.mci.labgroup3.common.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum BonusType {
    BEAM("BEAM"),
    SWAP("SWAP"),
    PUSH_FIXED("PUSH_FIXED"),
    PUSH_TWICE("PUSH_TWICE");

    private final String code;

    BonusType(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return this.code;
    }
}
