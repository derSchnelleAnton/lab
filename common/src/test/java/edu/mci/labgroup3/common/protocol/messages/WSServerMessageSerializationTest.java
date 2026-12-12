package edu.mci.labgroup3.common.protocol.messages;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.DisconnectReason;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.GameOverReason;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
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
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class WSServerMessageSerializationTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
        .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
        .build();

    private record MessageCase(String displayName, String json, WSServerSendable message) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    private record InvalidMessageCase(String displayName, String json) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    // Here we prepare test data for tests that should pass
    private static Stream<MessageCase> passingMessageCases() {
        return Stream.of(
            new MessageCase(
                "ServerInfo",
                """
                {"type":"SERVER_INFO","data":{"serverVersion":"1.0.0","serverTime":"2026-12-09T18:00:30Z","motd":"Welcome"}}
                """,
                new ServerInfo(new ServerInfo.ServerInfoData(
                    "1.0.0", OffsetDateTime.parse("2026-12-09T18:00:30Z"), "Welcome"))
            ),
            new MessageCase(
                "ConnectAck",
                """
                {"type":"CONNECT_ACK","data":{"playerId":"p-101","username":"Alice","playerColor":"RED","isAdmin":true,"identifierToken":"token-123"}}
                """,
                new ConnectAck(new ConnectAck.ConnectAckData(
                    "p-101", "Alice", PlayerColor.RED, true, "token-123"))
            ),
            new MessageCase(
                "LobbySettings",
                """
                {"type":"LOBBY_SETTINGS","data":{"settings":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSeconds":60,"bonusSpawnInterval":120},"defaults":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSeconds":60,"bonusSpawnInterval":120},"limits":{"maxPlayers":{"minimum":2,"maximum":4}}}}
                """,
                new LobbySettings(new LobbySettings.LobbySettingsData(
                    gameSettings(), gameSettings(),
                    Map.of("maxPlayers", settingLimit(2, 4))))
            ),
            new MessageCase(
                "LobbyState",
                """
                {"type":"LOBBY_STATE","data":{"players":[{"playerId":"p-101","username":"Alice","playerColor":"RED","isConnected":true,"isAiControlled":false,"isAdmin":true}],"canStart":true}}
                """,
                new LobbyState(new LobbyState.LobbyStateData(
                    List.of(new LobbyState.LobbyStateData.Player("p-101", "Alice", PlayerColor.RED, true, false, true)),
                    true))
            ),
            new MessageCase(
                "GameStarted",
                """
                {"type":"GAME_STARTED","data":{"rows":7,"cols":7,"gameEndTime":"2026-12-09T19:00:30Z","spareTile":{"entrances":["UP","RIGHT"],"rotation":1,"treasure":null,"bonus":null,"isFixed":false}}}
                """,
                new GameStarted(new GameStarted.GameStartedData(
                    7, 7, OffsetDateTime.parse("2026-12-09T19:00:30Z"), spareTile()))
            ),
            new MessageCase(
                "NextTreasure",
                """
                {"type":"NEXT_TREASURE","data":{"treasureId":4,"name":"Goldene Krone","remainingTreasureCount":6}}
                """,
                nextTreasure(4, "Goldene Krone", 6)
            ),
            new MessageCase(
                "NextTreasureWithoutActiveCard",
                """
                {"type":"NEXT_TREASURE","data":{"treasureId":null,"name":null,"remainingTreasureCount":0}}
                """,
                nextTreasure(null, null, 0)
            ),
            new MessageCase(
                "GameStateUpdate",
                """
                {
                  "type": "GAME_STATE_UPDATE",
                  "data": {
                    "board": {
                      "rows": 3,
                      "cols": 3,
                      "tiles": [
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ],
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ],
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ]
                      ],
                      "spareTile": {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": false},
                      "lastPush": null
                    },
                    "players": [
                      {
                        "playerId": "p-101",
                        "username": "Alice",
                        "playerColor": "RED",
                        "currentPosition": {"row": 0, "column": 0},
                        "homePosition": {"row": 0, "column": 0},
                        "remainingTreasureCount": 6,
                        "availableBonuses": ["BEAM"],
                        "isConnected": true,
                        "hasLeft": false,
                        "isAiControlled": false
                      }
                    ],
                    "currentTurnInfo": {
                      "activePlayerId": "p-101",
                      "turnState": "WAITING_FOR_PUSH",
                      "turnEndTime": "2026-12-09T18:00:30Z",
                      "reachablePositions": [{"row": 0, "column": 1}],
                      "activeBonus": null,
                      "remainingPushes": 1
                    }
                  }
                }
                """,
                gameStateUpdateWith(playerAtHome())
            ),
            new MessageCase(
                "GameStateUpdateWithPlayerHasLeft",
                """
                {
                  "type": "GAME_STATE_UPDATE",
                  "data": {
                    "board": {
                      "rows": 3,
                      "cols": 3,
                      "tiles": [
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ],
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ],
                        [
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true},
                          {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": true}
                        ]
                      ],
                      "spareTile": {"entrances": ["UP", "RIGHT"], "rotation": 1, "treasure": null, "bonus": null, "isFixed": false},
                      "lastPush": null
                    },
                    "players": [
                      {
                        "playerId": "p-101",
                        "username": "Alice",
                        "playerColor": "RED",
                        "currentPosition": null,
                        "homePosition": {"row": 0, "column": 0},
                        "remainingTreasureCount": 6,
                        "availableBonuses": [],
                        "isConnected": false,
                        "hasLeft": true,
                        "isAiControlled": false
                      }
                    ],
                    "currentTurnInfo": {
                      "activePlayerId": "p-101",
                      "turnState": "WAITING_FOR_PUSH",
                      "turnEndTime": "2026-12-09T18:00:30Z",
                      "reachablePositions": [{"row": 0, "column": 1}],
                      "activeBonus": null,
                      "remainingPushes": 1
                    }
                  }
                }
                """,
                gameStateUpdateWith(playerHasLeft())
            ),
            new MessageCase(
                "BonusSpawned",
                """
                {"type":"BONUS_SPAWNED","data":{"bonusId":"b-1","bonusType":"BEAM","position":{"row":0,"column":2}}}
                """,
                new BonusSpawned(new BonusSpawned.BonusSpawnedData(
                    "b-1", BonusType.BEAM, new Coordinates(0, 2)))
            ),
            new MessageCase(
                "BonusCollected",
                """
                {"type":"BONUS_COLLECTED","data":{"playerId":"p-101","bonusId":"b-1","bonusType":"BEAM"}}
                """,
                new BonusCollected(new BonusCollected.BonusCollectedData("p-101", "b-1", BonusType.BEAM))
            ),
            new MessageCase(
                "BonusUsedBeam",
                """
                {"type":"BONUS_USED","data":{"playerId":"p-101","bonusType":"BEAM","details":{"targetCoordinates":{"row":0,"column":2}}}}
                """,
                bonusUsed(BonusType.BEAM, beamDetails())
            ),
            new MessageCase(
                "BonusUsedPushTwice",
                """
                {"type":"BONUS_USED","data":{"playerId":"p-101","bonusType":"PUSH_TWICE","details":{"pushes":[{"rowIndex":1,"columnIndex":0,"rotation":1,"direction":"RIGHT"},{"rowIndex":1,"columnIndex":6,"rotation":2,"direction":"LEFT"}]}}}
                """,
                bonusUsed(BonusType.PUSH_TWICE, pushTwiceDetails())
            ),
            new MessageCase(
                "TreasureFound",
                """
                {"type":"TREASURE_FOUND","data":{"playerId":"p-101","treasureId":4,"treasureName":"Goldene Krone","pointsAwarded":10}}
                """,
                new TreasureFound(new TreasureFound.TreasureFoundData("p-101", 4, "Goldene Krone", 10))
            ),
            new MessageCase(
                "PlayerUpdated",
                """
                {"type":"PLAYER_UPDATED","data":{"playerId":"p-101","isAiControlled":false,"isConnected":true}}
                """,
                playerUpdated("p-101", false, true)
            ),
            new MessageCase(
                "PlayerUpdatedOnlyConnected",
                """
                {"type":"PLAYER_UPDATED","data":{"playerId":"p-101","isConnected":true}}
                """,
                playerUpdated("p-101", null, true)
            ),
            new MessageCase(
                "AchievementCatalog",
                """
                {"type":"ACHIEVEMENT_CATALOG","data":{"achievements":[{"achievement":"RUNNER","description":"Run fast"}]}}
                """,
                new AchievementCatalog(new AchievementCatalog.AchievementCatalogData(
                    List.of(new AchievementCatalog.AchievementCatalogData.Entry("RUNNER", "Run fast"))))
            ),
            new MessageCase(
                "AchievementUnlocked",
                """
                {"type":"ACHIEVEMENT_UNLOCKED","data":{"playerId":"p-101","achievement":"RUNNER","description":"Run fast","points":5}}
                """,
                new AchievementUnlocked(new AchievementUnlocked.AchievementUnlockedData(
                    "p-101", "RUNNER", "Run fast", 5))
            ),
            new MessageCase(
                "TimeoutWarning",
                """
                {"type":"TIMEOUT_WARNING","data":{"playerId":"p-101","countdownSeconds":3}}
                """,
                new TimeoutWarning(new TimeoutWarning.TimeoutWarningData("p-101", 3))
            ),
            new MessageCase(
                "PlayerDisconnected",
                """
                {"type":"PLAYER_DISCONNECTED","data":{"playerId":"p-101","reason":"TIMEOUT"}}
                """,
                new PlayerDisconnected(new PlayerDisconnected.PlayerDisconnectedData("p-101", DisconnectReason.TIMEOUT))
            ),
            new MessageCase(
                "GameOver",
                """
                {"type":"GAME_OVER","data":{"reason":"TIME_UP","winnerPlayerId":"p-102","ranking":[{"rank":1,"playerId":"p-102","username":"Bob","totalScore":42,"stats":{"stepsTaken":10,"tilesPushed":5,"treasuresCollected":3,"blockedPaths":1,"achievements":["RUNNER"]},"isConnected":true,"hasLeft":false,"scoreBreakdown":{"treasurePoints":37,"achievementPoints":5}}]}}
                """,
                new GameOver(new GameOver.GameOverData(
                    GameOverReason.TIME_UP, "p-102",
                    List.of(new GameOver.GameOverData.Ranking(
                        1, "p-102", "Bob", 42,
                        new GameOver.GameOverData.Stats(10, 5, 3, 1, List.of("RUNNER")),
                        true, false,
                        new GameOver.GameOverData.ScoreBreakdown(37, 5)))))
            ),
            new MessageCase(
                "RematchStatus",
                """
                {"type":"REMATCH_STATUS","data":{"readyPlayerIds":["p-101"],"timeoutSecondsRemaining":15,"isOpenForNewPlayers":true}}
                """,
                new RematchStatus(new RematchStatus.RematchStatusData(List.of("p-101"), 15, true))
            ),
            new MessageCase(
                "GameError",
                """
                {"type":"ERROR","data":{"errorCode":"NOT_YOUR_TURN","message":"Du bist nicht am Zug.","correlationType":"PUSH_TILE"}}
                """,
                new GameError(new GameError.ErrorData(
                    ErrorCode.NOT_YOUR_TURN, "Du bist nicht am Zug.", "PUSH_TILE"))
            ),
            new MessageCase(
                "GameErrorWithoutMessage",
                """
                {"type":"ERROR","data":{"errorCode":"NOT_YOUR_TURN","message":null,"correlationType":"PUSH_TILE"}}
                """,
                new GameError(new GameError.ErrorData(ErrorCode.NOT_YOUR_TURN, null, "PUSH_TILE"))
            )
        );
    }

    // Here we prepare test data for tests that must fail during deserialization
    private static Stream<InvalidMessageCase> failingMessageCases() {
        return Stream.of(
            new InvalidMessageCase(
                "ServerInfoWithLowercaseType",
                """
                {"type":"server_info","data":{"serverVersion":"1.0.0","serverTime":"2026-12-09T18:00:30Z","motd":"Welcome"}}
                """
            ),
            new InvalidMessageCase(
                "GameErrorWithTypoInErrorCode",
                """
                {"type":"ERROR","data":{"errorCode":"NOT_YOUR_TUEN","message":"Du bist nicht am Zug.","correlationType":"PUSH_TILE"}}
                """
            ),
            new InvalidMessageCase(
                "GameErrorWithoutCorrelationType",
                """
                {"type":"ERROR","data":{"errorCode":"NOT_YOUR_TURN","message":"Du bist nicht am Zug."}}
                """
            ),
            new InvalidMessageCase(
                "LobbySettingsWithoutLimits",
                """
                {"type":"LOBBY_SETTINGS","data":{"settings":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSeconds":60,"bonusSpawnInterval":120},"defaults":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSeconds":60,"bonusSpawnInterval":120}}}
                """
            ),
            new InvalidMessageCase(
                "GameStartedWithoutSpareTile",
                """
                {"type":"GAME_STARTED","data":{"rows":7,"cols":7,"gameEndTime":"2026-12-09T19:00:30Z"}}
                """
            ),
            new InvalidMessageCase(
                "LobbyStateWithoutCanStart",
                """
                {"type":"LOBBY_STATE","data":{"players":[]}}
                """
            ),
            new InvalidMessageCase(
                "PlayerDisconnectedWithUnknownReason",
                """
                {"type":"PLAYER_DISCONNECTED","data":{"playerId":"p-101","reason":"TIMED_OUT"}}
                """
            ),
            new InvalidMessageCase(
                "TimeoutWarningWithOldCountDownSeconds",
                """
                {"type":"TIMEOUT_WARNING","data":{"playerId":"p-101","countDownSeconds":3}}
                """
            ),
            new InvalidMessageCase(
                "TreasureFoundWithTreasureIdAsString",
                """
                {"type":"TREASURE_FOUND","data":{"playerId":"p-101","treasureId":"TREASURE_25","treasureName":"Goldene Krone","pointsAwarded":10}}
                """
            ),
            new InvalidMessageCase(
                "GameOverWithTypoInReason",
                """
                {"type":"GAME_OVER","data":{"reason":"TIME_UPP","winnerPlayerId":"p-102","ranking":[{"rank":1,"playerId":"p-102","username":"Bob","totalScore":42,"stats":{"stepsTaken":10,"tilesPushed":5,"treasuresCollected":3,"blockedPaths":1,"achievements":[]},"isConnected":true,"hasLeft":false,"scoreBreakdown":{"treasurePoints":37,"achievementPoints":5}}]}}
                """
            ),
            new InvalidMessageCase(
                "GameStateUpdateWithTypoInPlayerColor",
                """
                {"type":"GAME_STATE_UPDATE","data":{"board":{"rows":3,"cols":3,"tiles":[[{"entrances":["UP","RIGHT"],"rotation":1,"treasure":null,"bonus":null,"isFixed":true}]],"spareTile":{"entrances":["UP","RIGHT"],"rotation":1,"treasure":null,"bonus":null,"isFixed":false}},"players":[{"playerId":"p-101","username":"Alice","playerColor":"REDD","currentPosition":{"row":0,"column":0},"homePosition":{"row":0,"column":0},"remainingTreasureCount":6,"availableBonuses":[],"isConnected":true,"hasLeft":false,"isAiControlled":false}],"currentTurnInfo":{"activePlayerId":"p-101","turnState":"WAITING_FOR_PUSH","turnEndTime":"2026-12-09T18:00:30Z","reachablePositions":[],"remainingPushes":1}}}
                """
            ),
            new InvalidMessageCase(
                "GameStateUpdateWithTypoInTurnState",
                """
                {"type":"GAME_STATE_UPDATE","data":{"board":{"rows":3,"cols":3,"tiles":[[{"entrances":["UP","RIGHT"],"rotation":1,"treasure":null,"bonus":null,"isFixed":true}]],"spareTile":{"entrances":["UP","RIGHT"],"rotation":1,"treasure":null,"bonus":null,"isFixed":false}},"players":[{"playerId":"p-101","username":"Alice","playerColor":"RED","currentPosition":{"row":0,"column":0},"homePosition":{"row":0,"column":0},"remainingTreasureCount":6,"availableBonuses":[],"isConnected":true,"hasLeft":false,"isAiControlled":false}],"currentTurnInfo":{"activePlayerId":"p-101","turnState":"WAITING_FOR_PUSCH","turnEndTime":"2026-12-09T18:00:30Z","reachablePositions":[],"remainingPushes":1}}}
                """
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passingMessageCases")
    public void serializesToExpectedJson(MessageCase testCase) {
        String serializedMessage = assertDoesNotThrow(() -> objectMapper.writeValueAsString(testCase.message()));
        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(serializedMessage));
        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));
        assertEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passingMessageCases")
    public void deserializesFromJson(MessageCase testCase) {
        // Through the interface, so the type registry resolves the concrete class.
        WSServerSendable deserialized = assertDoesNotThrow(() ->
            objectMapper.readValue(testCase.json(), WSServerSendable.class));
        assertInstanceOf(testCase.message().getClass(), deserialized);

        // Reserializing the deserialized message must reproduce the original JSON.
        String reserialized = assertDoesNotThrow(() -> objectMapper.writeValueAsString(deserialized));
        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(reserialized));
        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));
        assertEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("failingMessageCases")
    public void rejectsInvalidJson(InvalidMessageCase testCase) {
        assertThrows(JacksonException.class,
            () -> objectMapper.readValue(testCase.json(), WSServerSendable.class));
    }

    // Helpers to keep the cases above readable

    private static GameSettings gameSettings() {
        return new GameSettings(new GameSettings.BoardSize(7, 7), 4, 6, 1800, 60, 120);
    }

    private static LobbySettings.LobbySettingsData.GameSettingLimit settingLimit(int minimum, Integer maximum) {
        LobbySettings.LobbySettingsData.GameSettingLimit limit =
            new LobbySettings.LobbySettingsData.GameSettingLimit(minimum);
        limit.setMaximum(maximum);
        return limit;
    }

    private static Tile spareTile() {
        return new Tile(List.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_90, false);
    }

    private static NextTreasure nextTreasure(Integer treasureId, String name, int remainingTreasureCount) {
        NextTreasure.NextTreasureData data =
            new NextTreasure.NextTreasureData(remainingTreasureCount);
        data.setTreasureId(treasureId);
        data.setName(name);
        return new NextTreasure(data);
    }

    private static BonusUsed.Details beamDetails() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setTargetCoordinates(new Coordinates(0, 2));
        return details;
    }

    private static BonusUsed.Details pushTwiceDetails() {
        BonusUsed.Details details = new BonusUsed.Details();
        details.setPushes(List.of(
            new Push(1, 0, Rotation.ROTATION_90, Direction.RIGHT),
            new Push(1, 6, Rotation.ROTATION_180, Direction.LEFT)));
        return details;
    }

    private static BonusUsed bonusUsed(BonusType bonusType, BonusUsed.Details details) {
        return new BonusUsed(new BonusUsed.BonusUsedData("p-101", bonusType, details));
    }

    private static PlayerUpdated playerUpdated(String playerId, Boolean isAiControlled, Boolean isConnected) {
        PlayerUpdated.PlayerUpdatedData data = new PlayerUpdated.PlayerUpdatedData(playerId);
        data.setIsAiControlled(isAiControlled);
        data.setIsConnected(isConnected);
        return new PlayerUpdated(data);
    }

    private static GameStateUpdate.GameStateUpdateData.Player playerAtHome() {
        GameStateUpdate.GameStateUpdateData.Player player =
            new GameStateUpdate.GameStateUpdateData.Player(
                "p-101", "Alice", PlayerColor.RED,
                new Coordinates(0, 0),
                6, List.of(BonusType.BEAM), true, false, false);
        player.setCurrentPosition(new Coordinates(0, 0));
        return player;
    }

    private static GameStateUpdate.GameStateUpdateData.Player playerHasLeft() {
        // currentPosition stays null, the figure was removed from the board.
        return new GameStateUpdate.GameStateUpdateData.Player(
            "p-101", "Alice", PlayerColor.RED,
            new Coordinates(0, 0),
            6, List.of(), false, true, false);
    }

    private static GameStateUpdate gameStateUpdateWith(GameStateUpdate.GameStateUpdateData.Player player) {
        Tile tile = new Tile(List.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_90, true);
        GameStateUpdate.GameStateUpdateData.Board board =
            new GameStateUpdate.GameStateUpdateData.Board(3, 3,
                List.of(List.of(tile, tile, tile), List.of(tile, tile, tile), List.of(tile, tile, tile)),
                spareTile());
        GameStateUpdate.GameStateUpdateData.CurrentTurnInfo currentTurnInfo =
            new GameStateUpdate.GameStateUpdateData.CurrentTurnInfo(
                "p-101", TurnState.WAITING_FOR_PUSH,
                OffsetDateTime.parse("2026-12-09T18:00:30Z"),
                List.of(new Coordinates(0, 1)), 1);
        GameStateUpdate.GameStateUpdateData data =
            new GameStateUpdate.GameStateUpdateData(board, List.of(player), currentTurnInfo);
        return new GameStateUpdate(data);
    }
}
