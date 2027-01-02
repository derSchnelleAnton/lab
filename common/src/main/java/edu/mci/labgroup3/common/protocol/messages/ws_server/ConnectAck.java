package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;
import lombok.ToString;

import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class ConnectAck implements WSServerSendable {
    public static final String TYPE = "CONNECT_ACK";

    private String type = TYPE;
    @NonNull private ConnectAckData data;

    @Data
    public static class ConnectAckData {
        @NonNull private String playerId;
        @NonNull private String username;
        @NonNull private PlayerColor playerColor;
        @NonNull private Boolean isAdmin;
        /** Secret of the player, so it is kept out of the text form used in logs. */
        @ToString.Exclude
        @NonNull private String identifierToken;
    }
}
