package edu.mci.labgroup3.player_client.test_support;

public class TestMessages {

    public static final String USERNAME = "Anna";

    public static final String SERVER_INFO_JSON = """
            {
              "type": "SERVER_INFO",
              "data": {
                "serverVersion": "1.0.0",
                "serverTime": "2026-12-24T12:00:00+01:00",
                "motd": "Welcome"
              }
            }
            """;
    public static final String LOBBY_SETTINGS_JSON = """
            {
              "type": "LOBBY_SETTINGS",
              "data": {
                "settings": {
                  "boardSize": {"rows": 7, "cols": 9},
                  "maxPlayers": 3,
                  "treasureCardCount": 6,
                  "gameDurationInSeconds": 1800,
                  "turnTimeoutInSeconds": 30,
                  "bonusSpawnInterval": 5
                },
                "defaults": {
                  "boardSize": {"rows": 7, "cols": 7},
                  "maxPlayers": 4,
                  "treasureCardCount": 6,
                  "gameDurationInSeconds": 0,
                  "turnTimeoutInSeconds": 30,
                  "bonusSpawnInterval": 3
                },
                "limits": {
                  "maxPlayers": {"minimum": 2, "maximum": 4},
                  "gameDurationInSeconds": {"minimum": 0}
                }
              }
            }
            """;

    public static final String GAME_STARTED_JSON = """
            {
              "type": "GAME_STARTED",
              "data": {
                "rows": 3,
                "cols": 3,
                "gameEndTime": "2026-12-24T12:30:00Z",
                "spareTile": {
                  "entrances": ["UP", "DOWN"],
                  "rotation": 0,
                  "treasure": null,
                  "bonus": null,
                  "isFixed": false
                }
              }
            }
            """;

    public static final String GAME_STATE_UPDATE_JSON = """
            {
              "type": "GAME_STATE_UPDATE",
              "data": {
                "board": {
                  "rows": 1,
                  "cols": 1,
                  "tiles": [[{
                    "entrances": ["UP", "RIGHT"],
                    "rotation": 0,
                    "treasure": {"id": 4},
                    "bonus": null,
                    "isFixed": false
                  }]],
                  "spareTile": {
                    "entrances": ["UP", "DOWN"],
                    "rotation": 0,
                    "treasure": null,
                    "bonus": null,
                    "isFixed": false
                  }
                },
                "players": [{
                  "playerId": "player-1",
                  "username": "Anna",
                  "playerColor": "RED",
                  "currentPosition": {"row": 0, "column": 0},
                  "homePosition": {"row": 0, "column": 0},
                  "remainingTreasureCount": 6,
                  "availableBonuses": [],
                  "isConnected": true,
                  "hasLeft": false,
                  "isAiControlled": false
                }],
                "currentTurnInfo": {
                  "activePlayerId": "player-1",
                  "turnState": "WAITING_FOR_PUSH",
                  "turnEndTime": "2026-12-24T12:01:00Z",
                  "reachablePositions": [],
                  "activeBonus": null,
                  "remainingPushes": 1
                }
              }
            }
            """;
}
