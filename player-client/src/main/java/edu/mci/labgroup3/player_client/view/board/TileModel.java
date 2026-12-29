package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;

import java.util.EnumSet;
import java.util.Set;

public record TileModel(Set<Direction> openings, Integer treasureId, BonusType bonus, boolean fixed) {

    public String imagePath() {
        String name = switch (openings.size()) {
            case 0 -> null;
            case 1 -> "sackgasse_" + angle(openings.iterator().next());
            case 2 -> twoOpenings();
            case 3 -> "t_verbindung_" + angle(opposite(closedSide()));
            default -> "kreuzung_000";
        };
        return name == null ? null : "labyrinth/tiles/" + name + ".svg";
    }

    private String twoOpenings() {
        boolean up = openings.contains(Direction.UP);
        boolean right = openings.contains(Direction.RIGHT);
        boolean down = openings.contains(Direction.DOWN);
        if (up && down) {
            return "gerade_000";
        }
        if (!up && !down) {
            return "gerade_090";
        }
        if (up) {
            return right ? "ecke_000" : "ecke_270";
        }
        return right ? "ecke_090" : "ecke_180";
    }

    private Direction closedSide() {
        return EnumSet.complementOf(EnumSet.copyOf(openings)).iterator().next();
    }

    private static Direction opposite(Direction direction) {
        return switch (direction) {
            case UP -> Direction.DOWN;
            case RIGHT -> Direction.LEFT;
            case DOWN -> Direction.UP;
            case LEFT -> Direction.RIGHT;
        };
    }

    private static String angle(Direction direction) {
        return switch (direction) {
            case UP -> "000";
            case RIGHT -> "090";
            case DOWN -> "180";
            case LEFT -> "270";
        };
    }
}