package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.Map;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;

@Data
public class LobbySettings implements WSServerSendable {
    public static final String TYPE = "LOBBY_SETTINGS";

    private String type = TYPE;
    @NonNull private LobbySettingsData data;

    @Data
    public static class LobbySettingsData {
        @NonNull private GameSettings settings;
        @NonNull private GameSettings defaults;
        @NonNull private Map<String, GameSettingLimit> limits;

        @Data
        public static class GameSettingLimit {
            @NonNull private Integer minimum;
            private Integer maximum; // null means there is no upper bound
        }
    }
}
