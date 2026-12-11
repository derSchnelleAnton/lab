package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class PassMove implements WSClientSendable {
    public static final String TYPE = "PASS_MOVE";

    private String type = TYPE;
    @NonNull private PassMoveData data;

    @Data
    public static class PassMoveData {

    }
}
