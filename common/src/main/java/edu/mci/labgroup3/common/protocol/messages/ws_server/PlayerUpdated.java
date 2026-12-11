package edu.mci.labgroup3.common.protocol.messages.ws_server;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class PlayerUpdated implements WSServerSendable {
    public static final String TYPE = "PLAYER_UPDATED";

    private String type = TYPE;
    @NonNull private PlayerUpdatedData data;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PlayerUpdatedData {
        @NonNull private String playerId;
        private Boolean isAiControlled;
        private Boolean isConnected;
    }
}
