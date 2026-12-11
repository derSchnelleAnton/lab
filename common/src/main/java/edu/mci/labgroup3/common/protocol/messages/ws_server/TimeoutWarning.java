package edu.mci.labgroup3.common.protocol.messages.ws_server;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data 
public class TimeoutWarning implements WSServerSendable {
    public static final String TYPE = "TIMEOUT_WARNING";

    private String type = TYPE;
    @NonNull private TimeoutWarningData data;

    @Data
    public static class TimeoutWarningData {
        @NonNull private String playerId;
        @NonNull private Integer countDownSeconds;
    }
}
