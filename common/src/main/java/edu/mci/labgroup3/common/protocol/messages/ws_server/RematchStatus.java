package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.List;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import lombok.Data;
import lombok.NonNull;

@Data
public class RematchStatus implements WSServerSendable {
    public static final String TYPE = "REMATCH_STATUS";

    private String type = TYPE;
    @NonNull private RematchStatusData data;

    @Data
    public static class RematchStatusData {
        @NonNull private List<String> readyPlayerIds;
        @NonNull private Integer timeoutSecondsRemaining;
        @NonNull private Boolean isOpenForNewPlayers;
    }
}
