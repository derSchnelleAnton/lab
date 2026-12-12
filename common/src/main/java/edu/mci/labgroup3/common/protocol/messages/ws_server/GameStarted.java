package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.time.OffsetDateTime;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import lombok.Data;
import lombok.NonNull;

@Data
public class GameStarted implements WSServerSendable {
    public static final String TYPE = "GAME_STARTED";

    private String type = TYPE;
    @NonNull private GameStartedData data;

    @Data
    public static class GameStartedData {
        @NonNull private Integer rows;
        @NonNull private Integer cols;
        @NonNull private OffsetDateTime gameEndTime;
        @NonNull private Tile spareTile;
    }
}
