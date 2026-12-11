package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.model.BonusType;

@Data 
public class BonusCollected implements WSServerSendable {
    public static final String TYPE = "BONUS_COLLECTED";

    private String type = TYPE;
    @NonNull private BonusCollectedData data;

    @Data
    public static class BonusCollectedData {
        @NonNull private String playerId;
        @NonNull private String bonusId;
        @NonNull private BonusType bonusType;
    }
}
