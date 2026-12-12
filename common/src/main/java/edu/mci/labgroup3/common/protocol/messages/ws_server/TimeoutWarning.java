package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class TimeoutWarning implements WSServerSendable {
    public static final String TYPE = "TIMEOUT_WARNING";

    private String type = TYPE;
    @NonNull private TimeoutWarningData data;

    @Data
    public static class TimeoutWarningData {
        @NonNull private String playerId;
        @NonNull private Integer countdownSeconds;
    }
}
