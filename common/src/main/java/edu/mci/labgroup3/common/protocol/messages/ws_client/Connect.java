package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class Connect implements WSClientSendable {
    public static final String TYPE = "CONNECT";

    private String type = TYPE;
    @NonNull private ConnectData data;

    @Data
    public static class ConnectData {
        @NonNull private String userName;
    }
}
