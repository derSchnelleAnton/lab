package edu.mci.labgroup3.common.protocol.messages.ws_client;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import lombok.Data;
import lombok.NonNull;

@Data
public class Connect implements WSClientSendable {
    public static final String TYPE = "CONNECT";

    private String type = TYPE;
    @NonNull
    private ConnectData data;

    @Data
    public static class ConnectData {
        @NonNull
        private String username;
    }
}
