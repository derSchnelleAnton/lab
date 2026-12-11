package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

@Data
public class MoveFigure implements WSClientSendable {
    public static final String TYPE = "MOVE_FIGURE";

    private String type = TYPE;
    @NonNull private MoveFigureData data;

    @Data
    public static class MoveFigureData {
        @NonNull private Coordinates targetCoordinates;
    }
}
