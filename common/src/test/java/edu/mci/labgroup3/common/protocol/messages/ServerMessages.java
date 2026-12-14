package edu.mci.labgroup3.common.protocol.messages;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.DisconnectReason;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.GameOverReason;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import edu.mci.labgroup3.common.protocol.messages.ws_server.AchievementCatalog;
import edu.mci.labgroup3.common.protocol.messages.ws_server.AchievementUnlocked;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusCollected;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusSpawned;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusUsed;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameOver;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import edu.mci.labgroup3.common.protocol.messages.ws_server.NextTreasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.PlayerDisconnected;
import edu.mci.labgroup3.common.protocol.messages.ws_server.PlayerUpdated;
import edu.mci.labgroup3.common.protocol.messages.ws_server.RematchStatus;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TimeoutWarning;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TreasureFound;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * This factory class returns messages usually sent by the game server.
 * For example:
 *      connectAck() returns the CONNECT_ACK message with exactly the payload
 *      a real game server would send.
 * 
 *      connectAck(String playerId, String username) lets you configure
 *      the payload but will format it in just the way we expect real messages
 *      to look like when they come in.
 * 
 *      raw() just lets you send any String. E.g. a broken CONNECT_ACK message
 *      that does not contain a playerId or the wrong format: "{"playerId": 123, ...}".
 *      For that, however, the whole broken message needs to be typed out in its json String
 *      representation.
 */
public final class ServerMessages {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private ServerMessages() {
    }

    public static String serverInfo() {
        return asJson(new ServerInfo(new ServerInfo.ServerInfoData(
            "1.0.0", OffsetDateTime.parse("2026-12-09T18:00:30Z"), "Welcome")));
    }

    public static String connectAck() {
        return connectAck("p-101", "Alice");
    }

    public static String connectAck(String playerId, String username) {
        return asJson(new ConnectAck(new ConnectAck.ConnectAckData(
            playerId, username, PlayerColor.RED, true, "token-123")));
    }

    public static String lobbySettings() {
        return asJson(new LobbySettings(new LobbySettings.LobbySettingsData(
            TestFixtures.settings(), TestFixtures.settings(),
            Map.of("maxPlayers", settingLimit(2, 4)))));
    }

    public static String lobbyState() {
        return asJson(new LobbyState(new LobbyState.LobbyStateData(
            List.of(new LobbyState.LobbyStateData.Player(
                "p-101", "Alice", PlayerColor.RED, true, false, true)),
            true)));
    }

    public static String gameStarted() {
        return asJson(new GameStarted(new GameStarted.GameStartedData(
            7, 7, OffsetDateTime.parse("2026-12-09T19:00:30Z"), TestFixtures.spareTile())));
    }

    public static String nextTreasure() {
        return nextTreasure(4, "Goldene Krone", 6);
    }

    public static String nextTreasure(Integer treasureId, String name, int remainingTreasureCount) {
        NextTreasure.NextTreasureData data = new NextTreasure.NextTreasureData(remainingTreasureCount);
        data.setTreasureId(treasureId);
        data.setName(name);
        return asJson(new NextTreasure(data));
    }

    public static String nextTreasureWithoutActiveCard() {
        return nextTreasure(null, null, 0);
    }

    public static String gameStateUpdate() {
        return gameStateUpdate(TestFixtures.playerAtHome());
    }

    public static String gameStateUpdate(GameStateUpdate.GameStateUpdateData.Player player) {
        Tile tile = TestFixtures.cornerTile();
        GameStateUpdate.GameStateUpdateData.Board board =
            new GameStateUpdate.GameStateUpdateData.Board(3, 3,
                List.of(List.of(tile, tile, tile), List.of(tile, tile, tile), List.of(tile, tile, tile)),
                TestFixtures.spareTile());
        GameStateUpdate.GameStateUpdateData.CurrentTurnInfo currentTurnInfo =
            new GameStateUpdate.GameStateUpdateData.CurrentTurnInfo(
                "p-101", TurnState.WAITING_FOR_PUSH,
                OffsetDateTime.parse("2026-12-09T18:00:30Z"),
                List.of(new Coordinates(0, 1)), 1);
        return asJson(new GameStateUpdate(
            new GameStateUpdate.GameStateUpdateData(board, List.of(player), currentTurnInfo)));
    }

    public static String gameStateUpdateWithPlayerHasLeft() {
        return gameStateUpdate(TestFixtures.playerHasLeft());
    }

    public static String bonusSpawned() {
        return asJson(new BonusSpawned(new BonusSpawned.BonusSpawnedData(
            "b-1", BonusType.BEAM, new Coordinates(0, 2))));
    }

    public static String bonusCollected() {
        return asJson(new BonusCollected(new BonusCollected.BonusCollectedData(
            "p-101", "b-1", BonusType.BEAM)));
    }

    public static String bonusUsedBeam() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setTargetCoordinates(new Coordinates(0, 2));
        return asJson(new BonusUsed(new BonusUsed.BonusUsedData("p-101", BonusType.BEAM, details)));
    }

    public static String bonusUsedSwap() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setSwappedWithPlayerId("p-102");
        return asJson(new BonusUsed(new BonusUsed.BonusUsedData("p-101", BonusType.SWAP, details)));
    }

    public static String bonusUsedPushFixed() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setPush(new Push(1, 0, Rotation.ROTATION_90, Direction.RIGHT));
        return asJson(new BonusUsed(new BonusUsed.BonusUsedData("p-101", BonusType.PUSH_FIXED, details)));
    }

    public static String bonusUsedPushTwice() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setPushes(List.of(
            new Push(1, 0, Rotation.ROTATION_90, Direction.RIGHT),
            new Push(1, 6, Rotation.ROTATION_180, Direction.LEFT)));
        return asJson(new BonusUsed(new BonusUsed.BonusUsedData("p-101", BonusType.PUSH_TWICE, details)));
    }

    public static String treasureFound() {
        return asJson(new TreasureFound(new TreasureFound.TreasureFoundData(
            "p-101", 4, "Goldene Krone", 10)));
    }

    public static String playerUpdated() {
        return playerUpdated("p-101", false, true);
    }

    public static String playerUpdated(String playerId, Boolean isAiControlled, Boolean isConnected) {
        PlayerUpdated.PlayerUpdatedData data = new PlayerUpdated.PlayerUpdatedData(playerId);
        data.setIsAiControlled(isAiControlled);
        data.setIsConnected(isConnected);
        return asJson(new PlayerUpdated(data));
    }

    public static String achievementCatalog() {
        return asJson(new AchievementCatalog(new AchievementCatalog.AchievementCatalogData(
            List.of(new AchievementCatalog.AchievementCatalogData.Entry("RUNNER", "Run fast")))));
    }

    public static String achievementUnlocked() {
        return asJson(new AchievementUnlocked(new AchievementUnlocked.AchievementUnlockedData(
            "p-101", "RUNNER", "Run fast", 5)));
    }

    public static String timeoutWarning() {
        return asJson(new TimeoutWarning(new TimeoutWarning.TimeoutWarningData("p-101", 3)));
    }

    public static String playerDisconnected() {
        return playerDisconnected("p-101", DisconnectReason.TIMEOUT);
    }

    public static String playerDisconnected(String playerId, DisconnectReason reason) {
        return asJson(new PlayerDisconnected(
            new PlayerDisconnected.PlayerDisconnectedData(playerId, reason)));
    }

    public static String gameOver() {
        return asJson(new GameOver(new GameOver.GameOverData(
            GameOverReason.TIME_UP, "p-102",
            List.of(new GameOver.GameOverData.Ranking(
                1, "p-102", "Bob", 42,
                new GameOver.GameOverData.Stats(10, 5, 3, 1, List.of("RUNNER")),
                true, false,
                new GameOver.GameOverData.ScoreBreakdown(37, 5))))));
    }

    public static String rematchStatus() {
        return asJson(new RematchStatus(new RematchStatus.RematchStatusData(
            List.of("p-101"), 15, true)));
    }

    public static String gameError() {
        return gameError(ErrorCode.NOT_YOUR_TURN, "PUSH_TILE");
    }

    public static String gameError(ErrorCode errorCode, String correlationType) {
        return asJson(new GameError(new GameError.ErrorData(
            errorCode, "Du bist nicht am Zug.", correlationType)));
    }

    // internal helper
    private static LobbySettings.LobbySettingsData.GameSettingLimit settingLimit(int minimum, Integer maximum) {
        LobbySettings.LobbySettingsData.GameSettingLimit limit =
            new LobbySettings.LobbySettingsData.GameSettingLimit(minimum);
        limit.setMaximum(maximum);
        return limit;
    }

    // internal helper
    private static String asJson(Sendable message) {
        try {
            return MAPPER.writeValueAsString(message);
        } catch (JacksonException e) {
            throw new IllegalStateException("Test message is not serializable", e);
        }
    }

    /** Raw payload for the error paths: corrupt JSON, unknown types, invalid values. */
    public static String raw(String json) {
        return json;
    }
}
