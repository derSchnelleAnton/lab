package edu.mci.labgroup3.common.domain;

import java.util.List;

/**
 * Home corners of the players. A figure starts on its home corner and has to return there after
 * collecting all treasures.
 */
public final class HomeCorners {

    private static final int MIN_PLAYERS = 1;
    private static final int MAX_PLAYERS = 4;
    private static final int MIN_DIMENSION = 3;

    private HomeCorners() {
    }

    /**
     * Returns the home corners for the given number of players. The order is: top left,
     * bottom right, top right, bottom left. Two players therefore start in opposite corners.
     *
     * @param playerCount number of players, 1 to 4
     * @param rows        number of board rows, odd and at least 3
     * @param cols        number of board columns, odd and at least 3
     * @return an unmodifiable list with one corner per player
     * @throws IllegalArgumentException if an argument is outside its range
     */
    public static List<Position> forPlayers(int playerCount, int rows, int cols) {
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException("Player count must be between " + MIN_PLAYERS
                    + " and " + MAX_PLAYERS + ", got: " + playerCount);
        }
        validateDimension(rows);
        validateDimension(cols);
        List<Position> corners = List.of(
                new Position(0, 0),
                new Position(rows - 1, cols - 1),
                new Position(0, cols - 1),
                new Position(rows - 1, 0));
        return corners.subList(0, playerCount);
    }

    private static void validateDimension(int dim) {
        if (dim < MIN_DIMENSION || dim % 2 == 0) {
            throw new IllegalArgumentException(
                    "Board dimension must be odd and at least " + MIN_DIMENSION + ", got: " + dim);
        }
    }
}
