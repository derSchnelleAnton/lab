package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.time.OffsetDateTime;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data 
public class ServerInfo implements WSServerSendable {
    public static final String TYPE = "SERVER_INFO";

    private String type = TYPE;
    @NonNull private ServerInfoData data;

    @Data
    public static class ServerInfoData {
        @NonNull private String serverVersion;
        @NonNull private OffsetDateTime serverTime;
        @NonNull private String motd;
    }
}
