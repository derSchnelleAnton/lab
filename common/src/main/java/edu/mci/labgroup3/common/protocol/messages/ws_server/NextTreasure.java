package edu.mci.labgroup3.common.protocol.messages.ws_server;

import edu.mci.labgroup3.common.model.TreasureType;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data
public class NextTreasure implements WSServerSendable {
    public static final String TYPE = "NEXT_TREASURE";

    private String type = TYPE;
    @NonNull private NextTreasureData data;

    @Data
    public static class NextTreasureData {
        @NonNull private TreasureType treasureId;
        @NonNull private String name;
        @NonNull private Integer remainingTreasureCount;
    }
}
