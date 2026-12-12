package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class SetAIMode implements WSClientSendable {
    public static final String TYPE = "SET_AI_MODE";

    private String type = TYPE;
    @NonNull private SetAIModeData data;

    @Data
    public static class SetAIModeData {
        @NonNull private Boolean enabled;
    }
}
