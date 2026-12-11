package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.time.OffsetDateTime;
import java.util.List;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate.GameStateUpdateData.Treasure;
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

        @Data
        public static class SpareTile {
            @NonNull private List<Direction> entrances;
            @NonNull private Rotation rotation;
            private Treasure treasure;
            private BonusType bonus;
            @NonNull private Boolean isFixed;
        }
    }
}
