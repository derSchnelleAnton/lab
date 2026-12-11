package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class TreasureFound implements WSServerSendable {
    public static final String TYPE = "TREASURE_FOUND";

    private String type = TYPE;
    @NonNull private TreasureFoundData data;

    @Data
    public static class TreasureFoundData {
        @NonNull private String playerId;
        @NonNull private Integer treasureId; // common treasure id 0-23
        @NonNull private String treasureName;
        @NonNull private Integer pointsAwarded;
    }
}
