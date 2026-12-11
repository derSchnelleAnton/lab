package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.List;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.model.GameOverReason;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class GameOver implements WSServerSendable {
    public static final String TYPE = "GAME_OVER";

    private String type = TYPE;
    @NonNull private GameOverData data;

    @Data
    public static class GameOverData {
        @NonNull private GameOverReason reason;
        @NonNull private String winnerPlayerId;
        @NonNull private List<Ranking> ranking;

        @Data
        public static class Ranking {
            @NonNull private Integer rank;
            @NonNull private String playerId;
            @NonNull private String username;
            @NonNull private Integer totalScore;
            @NonNull private Stats stats;
            @NonNull private Boolean isConnected;
            @NonNull private Boolean hasLeft;
            @NonNull private ScoreBreakdown scoreBreakdown;
        }

        @Data
        public static class Stats {
            @NonNull private Integer stepsTaken;
            @NonNull private Integer tilesPushed;
            @NonNull private Integer treasuresCollected;
            @NonNull private Integer blockedPaths;
            @NonNull private List<String> achievements;
        }

        @Data
        public static class ScoreBreakdown {
            @NonNull private Integer treasurePoints;
            @NonNull private Integer achievementPoints;
        }
    }
}
