package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.PlayerColor;

public enum PawnStyle {
    RED("koralle", "raute"),
    BLUE("blau", "kreis"),
    GREEN("gruen", "quadrat"),
    YELLOW("gelb", "stern");

    private final String pawnFile;
    private final String markerFile;

    PawnStyle(String pawnFile, String markerFile) {
        this.pawnFile = pawnFile;
        this.markerFile = markerFile;
    }

    public static PawnStyle getColor(PlayerColor color) {
        return switch (color) {
            case RED -> RED;
            case BLUE -> BLUE;
            case GREEN -> GREEN;
            case YELLOW -> YELLOW;
        };
    }

    public String pawnPath() {
        return "labyrinth/pawns/figur_" + pawnFile + ".svg";
    }

    public String markerPath() {
        return "labyrinth/markers/" + markerFile + ".svg";
    }

    public String getTranslationKey() {
        return "game-board-view.style." + name();
    }
}