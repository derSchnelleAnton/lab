package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class RematchRequest implements WSClientSendable {
    public static final String TYPE = "REMATCH_REQUEST";

    private String type = TYPE;
    @NonNull private RematchRequestData data;

    @Data 
    public static class RematchRequestData {
        @NonNull private Boolean ready;
    }
}
