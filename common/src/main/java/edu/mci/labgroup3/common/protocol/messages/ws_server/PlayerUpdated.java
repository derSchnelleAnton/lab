package edu.mci.labgroup3.common.protocol.messages.ws_server;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data 
public class PlayerUpdated implements WSServerSendable {
    public static final String TYPE = "PLAYER_UPDATED";

    private String type = TYPE;
    @NonNull private PlayerUpdatedData data;

    @Data
    public static class PlayerUpdatedData {
        @NonNull private String playerId;
        @NonNull private Boolean isAiControlled;
        @NonNull private Boolean isConnected;
    }
}
