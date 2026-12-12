package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class GameError implements WSServerSendable {
    public static final String TYPE = "ERROR";

    private String type = TYPE;
    @NonNull private ErrorData data;

    @Data
    @AllArgsConstructor
    public static class ErrorData {
        @NonNull private ErrorCode errorCode;
        private String message;
        @NonNull private String correlationType;
    }
}
