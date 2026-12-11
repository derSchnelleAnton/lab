package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class StartGame implements WSClientSendable {
    public static final String TYPE = "START_GAME";

    private String type = TYPE;
    @NonNull private StartGameData data;

    @Data
    public static class StartGameData {
        @NonNull private Integer maxPlayers;
        @NonNull private Integer treasureCardCount;
        @NonNull private Integer gameDurationInSeconds;
        @NonNull private Integer turnTimeoutInSecond;
        @NonNull private Integer bonusSpawnInterval;
        @NonNull private BoardSize boardSize;

        @Data
        public static class BoardSize {
            @NonNull private Integer rows;
            @NonNull private Integer cols;
        }
    }
}
