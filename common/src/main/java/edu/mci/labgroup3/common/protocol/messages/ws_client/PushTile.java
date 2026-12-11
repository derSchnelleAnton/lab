package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data
public class PushTile implements WSClientSendable {
    public static final String TYPE = "PUSH_TILE";

    private String type = TYPE;
    @NonNull private PushTileData data;

    @Data
    public static class PushTileData {
        @NonNull private Integer rowIndex;
        @NonNull private Integer columnIndex;
        @NonNull private Rotation rotation;
        @NonNull private Direction direction;
    }
}
