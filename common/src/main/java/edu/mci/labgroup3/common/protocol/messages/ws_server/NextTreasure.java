package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class NextTreasure implements WSServerSendable {
    public static final String TYPE = "NEXT_TREASURE";

    private String type = TYPE;
    @NonNull private NextTreasureData data;

    @Data
    public static class NextTreasureData {
        /**
         * Common treasure id 0-23. Nullable in the protocol: treasureId and name
         * are explicitly null when remainingTreasureCount is 0 (no active treasure
         * card, instead return to the homePosition).
         */ 
        private Integer treasureId;
        private String name;
        @NonNull private Integer remainingTreasureCount;
    }
}
