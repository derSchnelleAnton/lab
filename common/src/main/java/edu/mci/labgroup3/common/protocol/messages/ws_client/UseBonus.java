package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class UseBonus implements WSClientSendable {
    public static final String TYPE = "USE_BONUS";

    private String type = TYPE;
    @NonNull private UseBonusData data;

    @Data
    public static class UseBonusData {
        @NonNull private BonusType bonusType;
        @NonNull private Params params;
        
        @Data
        public static class Params {
            @NonNull private TargetCoordinates targetCoordinates;

            @Data
            public static class TargetCoordinates {
                @NonNull private Integer row;
                @NonNull private Integer column;
            }
        }
    }

}
