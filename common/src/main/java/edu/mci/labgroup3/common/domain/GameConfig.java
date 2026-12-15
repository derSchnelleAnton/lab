package edu.mci.labgroup3.common.domain;

/**
 * Validated game configuration. All values are checked on construction;
 * {@link IllegalArgumentException} is thrown on any violation.
 *
 * <p>Use {@link #withDefaults()} to obtain a ready-to-play configuration.
 *
 * <p>bonusSpawnInterval is measured in rounds, not seconds (see asyncapi.yaml).
 * The default value of 3 is preliminary and subject to team agreement.
 *
 * <p>Implements FA-02, FA-12, FA-22, FA-23, FA-24.
 *
 * @param rows                  number of board rows, odd, 3 to 15
 * @param cols                  number of board columns, odd, 3 to 15
 * @param maxPlayers            maximum number of players, 2 to 4
 * @param treasureCardCount     treasure cards per player, at least 0
 * @param gameDurationInSeconds game duration in seconds, 0 = unlimited
 * @param turnTimeoutInSeconds  time limit per turn in seconds; 0 is accepted but its meaning
 *                              is not defined by the protocol (see TODO in the constructor)
 * @param bonusSpawnInterval    rounds between bonus spawns; 0 is accepted but its meaning
 *                              is not defined by the protocol (see TODO in the constructor)
 */
public record GameConfig(
        int rows,
        int cols,
        int maxPlayers,
        int treasureCardCount,
        int gameDurationInSeconds,
        int turnTimeoutInSeconds,
        int bonusSpawnInterval) {

    private static final int MIN_DIMENSION = 3;
    // Our own limit: the protocol's BoardDimension has no upper bound, so do not apply
    // this check to boards received from other servers.
    private static final int MAX_DIMENSION = 15;
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 4;
    private static final int MAX_TOTAL_TREASURES = 24;

    private static final int DEFAULT_ROWS = 7;
    private static final int DEFAULT_COLS = 7;
    private static final int DEFAULT_MAX_PLAYERS = 2;
    private static final int DEFAULT_TREASURE_CARD_COUNT = 6;
    private static final int DEFAULT_GAME_DURATION_IN_SECONDS = 1800;
    private static final int DEFAULT_TURN_TIMEOUT_IN_SECONDS = 60;
    private static final int DEFAULT_BONUS_SPAWN_INTERVAL = 3;

    /**
     * Creates a validated configuration.
     *
     * @throws IllegalArgumentException if a dimension is even or outside 3 to 15, maxPlayers is
     *                                  outside 2 to 4, a duration or interval is negative, or
     *                                  {@code treasureCardCount * maxPlayers} exceeds 24
     */
    public GameConfig {
        validateDimension(rows, "rows");
        validateDimension(cols, "cols");

        if (maxPlayers < MIN_PLAYERS || maxPlayers > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                "maxPlayers must be between " + MIN_PLAYERS + " and " + MAX_PLAYERS + ", got: " + maxPlayers);
        }

        if (treasureCardCount < 0) {
            throw new IllegalArgumentException(
                "treasureCardCount must not be negative, got: " + treasureCardCount);
        }

        // Deliberately stricter than asyncapi.yaml, which checks the product against the actual
        // number of players: we check against maxPlayers so that a lobby can never be filled
        // beyond the available 24 treasures. Guard against integer overflow before multiplying.
        if (treasureCardCount > MAX_TOTAL_TREASURES / maxPlayers) {
            throw new IllegalArgumentException(
                "treasureCardCount * maxPlayers must not exceed " + MAX_TOTAL_TREASURES
                    + ", got: " + treasureCardCount + " * " + maxPlayers);
        }

        if (gameDurationInSeconds < 0) {
            throw new IllegalArgumentException(
                "gameDurationInSeconds must not be negative, got: " + gameDurationInSeconds);
        }

        // TODO: the protocol leaves the meaning of 0 open ("no time limit" or "turn ends
        // immediately"). The FA-26 turn timer must handle 0 explicitly. Decide with the team.
        if (turnTimeoutInSeconds < 0) {
            throw new IllegalArgumentException(
                "turnTimeoutInSeconds must not be negative, got: " + turnTimeoutInSeconds);
        }

        // TODO: the protocol leaves the meaning of 0 open ("no bonuses" or "every round").
        // Callers must handle 0 before computing round % bonusSpawnInterval (division by zero).
        if (bonusSpawnInterval < 0) {
            throw new IllegalArgumentException(
                "bonusSpawnInterval must not be negative, got: " + bonusSpawnInterval);
        }
    }

    /**
     * Returns the default configuration (FA-24): 7 x 7 board, 2 players, 6 treasure cards
     * per player, 1800 s game duration, 60 s turn time limit, bonus every 3 rounds.
     *
     * @return a valid default configuration
     */
    public static GameConfig withDefaults() {
        return new GameConfig(
            DEFAULT_ROWS,
            DEFAULT_COLS,
            DEFAULT_MAX_PLAYERS,
            DEFAULT_TREASURE_CARD_COUNT,
            DEFAULT_GAME_DURATION_IN_SECONDS,
            DEFAULT_TURN_TIMEOUT_IN_SECONDS,
            DEFAULT_BONUS_SPAWN_INTERVAL);
    }

    private static void validateDimension(int value, String name) {
        if (value < MIN_DIMENSION || value > MAX_DIMENSION) {
            throw new IllegalArgumentException(
                name + " must be between " + MIN_DIMENSION + " and " + MAX_DIMENSION + ", got: " + value);
        }
        if (value % 2 == 0) {
            throw new IllegalArgumentException(name + " must be odd, got: " + value);
        }
    }
}
