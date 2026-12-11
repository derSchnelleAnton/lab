package edu.mci.labgroup3.common.protocol.messages.ws_server;

import edu.mci.labgroup3.common.model.TreasureType;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data 
public class TreasureFound implements WSServerSendable {
    public static final String TYPE = "TREASURE_FOUND";

    private String type = TYPE;
    @NonNull private TreasureFoundData data;

    @Data
    public static class TreasureFoundData {
        @NonNull private String playerId;
        @NonNull private TreasureType treasureId;
        @NonNull private String treasureName;
        @NonNull private Integer pointsAwarded;
    }
}
