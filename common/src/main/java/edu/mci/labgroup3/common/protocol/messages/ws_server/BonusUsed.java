package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data 
public class BonusUsed implements WSServerSendable {
    public static final String TYPE = "BONUS_USED";

    private String type = TYPE;
    @NonNull private BonusUsedData data;

    @Data
    public static class BonusUsedData {
        @NonNull private String playerId;
        @NonNull private BonusType bonusType;
        @NonNull private Details details;

        @Data
        public static class Details {
            @NonNull private TargetCoordinates targetCoordinates;
        }

        @Data
        public static class TargetCoordinates {
            @NonNull private Integer row;
            @NonNull private Integer column;
        }
    }
}
