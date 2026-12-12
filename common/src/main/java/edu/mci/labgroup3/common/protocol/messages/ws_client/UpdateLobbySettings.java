package edu.mci.labgroup3.common.protocol.messages.ws_client;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import lombok.Data;
import lombok.NonNull;

@Data
public class UpdateLobbySettings implements WSClientSendable {
    public static final String TYPE = "UPDATE_LOBBY_SETTINGS";

    private String type = TYPE;
    @NonNull private UpdateLobbySettingsData data;

    @Data
    public static class UpdateLobbySettingsData {
        @NonNull private GameSettings settings;
    }
}
