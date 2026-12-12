package edu.mci.labgroup3.common.protocol.messages.ws_server;

import edu.mci.labgroup3.common.model.DisconnectReason;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data 
public class PlayerDisconnected implements WSServerSendable {
    public static final String TYPE = "PLAYER_DISCONNECTED";

    private String type = TYPE;
    @NonNull private PlayerDisconnectedData data;

    @Data
    public static class PlayerDisconnectedData {
        @NonNull private String playerId;
        @NonNull private DisconnectReason reason;
    }
}
