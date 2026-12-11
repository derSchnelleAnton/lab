package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.List;

import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data
public class LobbyState implements WSServerSendable {
    public static final String TYPE = "LOBBY_STATE";

    private String type = TYPE;
    @NonNull private LobbyStateData data;

    @Data
    public static class LobbyStateData {
        @NonNull private List<Player> players;
        @NonNull private Boolean canStart;

        @Data
        public static class Player {
            @NonNull private String playerId;
            @NonNull private String username;
            @NonNull private PlayerColor playerColor;
            @NonNull private Boolean isConnected;
            @NonNull private Boolean isAiControlled;
            @NonNull private Boolean isAdmin;
        }
    }
}
