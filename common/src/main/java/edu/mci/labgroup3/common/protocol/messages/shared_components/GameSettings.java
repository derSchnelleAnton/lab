package edu.mci.labgroup3.common.protocol.messages.shared_components;

import lombok.Data;
import lombok.NonNull;

@Data
public class GameSettings {
    @NonNull private BoardSize boardSize;
    @NonNull private Integer maxPlayers;
    @NonNull private Integer treasureCardCount;
    @NonNull private Integer gameDurationInSeconds;
    @NonNull private Integer turnTimeoutInSeconds;
    @NonNull private Integer bonusSpawnInterval;

    @Data
    public static class BoardSize {
        @NonNull private Integer rows;
        @NonNull private Integer cols;
    }
}
