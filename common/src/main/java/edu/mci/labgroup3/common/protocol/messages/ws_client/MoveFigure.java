package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;

@Data 
public class MoveFigure implements WSClientSendable {
    public static final String TYPE = "MOVE_FIGURE";

    private String type = TYPE;
    @NonNull private MoveFigureData data;

    @Data 
    public static class MoveFigureData {
        @NonNull private TargetCoordinates targetCoordinates;

        @Data
        public static class TargetCoordinates {
            @NonNull private Integer row;
            @NonNull private Integer column;
        }
    }
}
