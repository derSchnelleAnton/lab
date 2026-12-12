package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;

@Data
public class PushTile implements WSClientSendable {
    public static final String TYPE = "PUSH_TILE";

    private String type = TYPE;
    @NonNull private PushTileData data;

    @EqualsAndHashCode(callSuper = true)
    @ToString(callSuper = true)
    public static class PushTileData extends Push {
        public PushTileData(
            Integer rowIndex, Integer columnIndex, Rotation rotation, Direction direction) {
            super(rowIndex, columnIndex, rotation, direction);
        }
    }
}
