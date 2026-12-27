package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GameConfigTest {

    // Valid values that differ from the defaults and from each other, so that mixed-up parameters are noticed.
    private static final int ROWS = 5;
    private static final int COLS = 9;
    private static final int MAX_PLAYERS = 3;
    private static final int TREASURE_CARD_COUNT = 8;
    private static final int GAME_DURATION_IN_SECONDS = 900;
    private static final int TURN_TIMEOUT_IN_SECONDS = 45;
    private static final int BONUS_SPAWN_INTERVAL = 4;

    private static final int DEFAULT_ROWS = 7;
    private static final int DEFAULT_COLS = 7;
    private static final int DEFAULT_MAX_PLAYERS = 2;
    private static final int DEFAULT_TREASURE_CARD_COUNT = 6;
    private static final int DEFAULT_GAME_DURATION_IN_SECONDS = 1800;
    private static final int DEFAULT_TURN_TIMEOUT_IN_SECONDS = 60;
    private static final int DEFAULT_BONUS_SPAWN_INTERVAL = 3; // in rounds, not seconds (asyncapi.yaml)

    private static final int NO_TREASURES = 0;
    private static final int UNLIMITED = 0;
    // Lower boundary without a defined meaning: the protocol leaves 0 open for turn timeout and bonus interval.
    private static final int ZERO = 0;
    private static final int NEGATIVE = -1;

    // --- valid configuration ---

    @Test
    @DisplayName("FA-02: valid configuration is accepted and keeps all values")
    void acceptsValidConfiguration() {
        GameConfig config = new GameConfig(ROWS, COLS, MAX_PLAYERS, TREASURE_CARD_COUNT,
            GAME_DURATION_IN_SECONDS, TURN_TIMEOUT_IN_SECONDS, BONUS_SPAWN_INTERVAL);

        assertEquals(ROWS, config.rows());
        assertEquals(COLS, config.cols());
        assertEquals(MAX_PLAYERS, config.maxPlayers());
        assertEquals(TREASURE_CARD_COUNT, config.treasureCardCount());
        assertEquals(GAME_DURATION_IN_SECONDS, config.gameDurationInSeconds());
        assertEquals(TURN_TIMEOUT_IN_SECONDS, config.turnTimeoutInSeconds());
        assertEquals(BONUS_SPAWN_INTERVAL, config.bonusSpawnInterval());
    }

    // --- board size ---

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"3, 3", "3, 15", "15, 3", "15, 15"})
    @DisplayName("FA-02: smallest and largest board dimensions are accepted")
    void acceptsBoardSizeLimits(int rows, int cols) {
        GameConfig config = configWithBoardSize(rows, cols);

        assertEquals(rows, config.rows());
        assertEquals(cols, config.cols());
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"4, 7", "7, 4", "14, 14"})
    @DisplayName("FA-02: even board dimension is rejected")
    void rejectsEvenBoardDimension(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> configWithBoardSize(rows, cols));
    }

    // Odd values only, so that the lower limit is the only violated rule.
    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"1, 7", "7, 1", "-3, 7", "7, -3"})
    @DisplayName("FA-02: board dimension below 3 is rejected")
    void rejectsTooSmallBoardDimension(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> configWithBoardSize(rows, cols));
    }

    // Odd values only, so that the upper limit is the only violated rule.
    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"17, 7", "7, 17"})
    @DisplayName("FA-02: board dimension above 15 is rejected")
    void rejectsTooLargeBoardDimension(int rows, int cols) {
        assertThrows(IllegalArgumentException.class, () -> configWithBoardSize(rows, cols));
    }

    // --- players ---

    // No treasures, so that the player limit is the only violated rule.
    @ParameterizedTest(name = "maxPlayers = {0}")
    @ValueSource(ints = {1, 0, -1})
    @DisplayName("FA-02: maxPlayers below 2 is rejected")
    void rejectsTooFewPlayers(int maxPlayers) {
        assertThrows(IllegalArgumentException.class, () -> configWithPlayersAndTreasures(maxPlayers, NO_TREASURES));
    }

    @ParameterizedTest(name = "maxPlayers = {0}")
    @ValueSource(ints = {5, 6})
    @DisplayName("FA-02: maxPlayers above 4 is rejected")
    void rejectsTooManyPlayers(int maxPlayers) {
        assertThrows(IllegalArgumentException.class, () -> configWithPlayersAndTreasures(maxPlayers, NO_TREASURES));
    }

    // --- treasure cards ---

    @ParameterizedTest(name = "{0} players, {1} cards each")
    @CsvSource({"2, 0", "2, 12", "3, 8", "4, 6"})
    @DisplayName("FA-02: up to 24 treasure cards in total are accepted")
    void acceptsTreasureCardsUpToTotalLimit(int maxPlayers, int treasureCardCount) {
        GameConfig config = configWithPlayersAndTreasures(maxPlayers, treasureCardCount);

        assertEquals(maxPlayers, config.maxPlayers());
        assertEquals(treasureCardCount, config.treasureCardCount());
    }

    // The last case overflows int: 2 * 2147483647 is -2, which would pass a check of the product alone.
    @ParameterizedTest(name = "{0} players, {1} cards each")
    @CsvSource({"2, 13", "3, 9", "4, 7", "2, 2147483647"})
    @DisplayName("FA-02: more than 24 treasure cards in total are rejected")
    void rejectsTooManyTreasureCards(int maxPlayers, int treasureCardCount) {
        assertThrows(IllegalArgumentException.class,
            () -> configWithPlayersAndTreasures(maxPlayers, treasureCardCount));
    }

    @Test
    @DisplayName("FA-02: negative treasureCardCount is rejected")
    void rejectsNegativeTreasureCardCount() {
        assertThrows(IllegalArgumentException.class, () -> configWithPlayersAndTreasures(MAX_PLAYERS, NEGATIVE));
    }

    // --- game duration, turn timeout and bonus interval ---

    @Test
    @DisplayName("FA-12: gameDurationInSeconds = 0 is accepted as unlimited")
    void acceptsUnlimitedGameDuration() {
        GameConfig config = configWithTiming(UNLIMITED, TURN_TIMEOUT_IN_SECONDS, BONUS_SPAWN_INTERVAL);

        assertEquals(UNLIMITED, config.gameDurationInSeconds());
    }

    @Test
    @DisplayName("FA-12: negative gameDurationInSeconds is rejected")
    void rejectsNegativeGameDuration() {
        assertThrows(IllegalArgumentException.class,
            () -> configWithTiming(NEGATIVE, TURN_TIMEOUT_IN_SECONDS, BONUS_SPAWN_INTERVAL));
    }

    @Test
    @DisplayName("FA-22: turnTimeoutInSeconds = 0 is accepted")
    void acceptsZeroTurnTimeout() {
        GameConfig config = configWithTiming(GAME_DURATION_IN_SECONDS, ZERO, BONUS_SPAWN_INTERVAL);

        assertEquals(ZERO, config.turnTimeoutInSeconds());
    }

    @Test
    @DisplayName("FA-22: negative turnTimeoutInSeconds is rejected")
    void rejectsNegativeTurnTimeout() {
        assertThrows(IllegalArgumentException.class,
            () -> configWithTiming(GAME_DURATION_IN_SECONDS, NEGATIVE, BONUS_SPAWN_INTERVAL));
    }

    @Test
    @DisplayName("FA-23: bonusSpawnInterval = 0 is accepted")
    void acceptsZeroBonusSpawnInterval() {
        GameConfig config = configWithTiming(GAME_DURATION_IN_SECONDS, TURN_TIMEOUT_IN_SECONDS, ZERO);

        assertEquals(ZERO, config.bonusSpawnInterval());
    }

    @Test
    @DisplayName("FA-23: negative bonusSpawnInterval is rejected")
    void rejectsNegativeBonusSpawnInterval() {
        assertThrows(IllegalArgumentException.class,
            () -> configWithTiming(GAME_DURATION_IN_SECONDS, TURN_TIMEOUT_IN_SECONDS, NEGATIVE));
    }

    // --- defaults ---

    @Test
    @DisplayName("FA-24: default values are used when no configuration is given")
    void providesDefaults() {
        GameConfig config = GameConfig.withDefaults();

        assertEquals(DEFAULT_ROWS, config.rows());
        assertEquals(DEFAULT_COLS, config.cols());
        assertEquals(DEFAULT_MAX_PLAYERS, config.maxPlayers());
        assertEquals(DEFAULT_TREASURE_CARD_COUNT, config.treasureCardCount());
        assertEquals(DEFAULT_GAME_DURATION_IN_SECONDS, config.gameDurationInSeconds());
        assertEquals(DEFAULT_TURN_TIMEOUT_IN_SECONDS, config.turnTimeoutInSeconds());
        assertEquals(DEFAULT_BONUS_SPAWN_INTERVAL, config.bonusSpawnInterval());
    }

    // --- helpers: all values that are not passed in are valid ---

    private static GameConfig configWithBoardSize(int rows, int cols) {
        return new GameConfig(rows, cols, MAX_PLAYERS, TREASURE_CARD_COUNT,
            GAME_DURATION_IN_SECONDS, TURN_TIMEOUT_IN_SECONDS, BONUS_SPAWN_INTERVAL);
    }

    private static GameConfig configWithPlayersAndTreasures(int maxPlayers, int treasureCardCount) {
        return new GameConfig(ROWS, COLS, maxPlayers, treasureCardCount,
            GAME_DURATION_IN_SECONDS, TURN_TIMEOUT_IN_SECONDS, BONUS_SPAWN_INTERVAL);
    }

    private static GameConfig configWithTiming(int gameDurationInSeconds, int turnTimeoutInSeconds,
            int bonusSpawnInterval) {
        return new GameConfig(ROWS, COLS, MAX_PLAYERS, TREASURE_CARD_COUNT,
            gameDurationInSeconds, turnTimeoutInSeconds, bonusSpawnInterval);
    }
}
