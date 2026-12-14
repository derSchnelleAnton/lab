package edu.mci.labgroup3.common.protocol.messages.rest;

import edu.mci.labgroup3.common.protocol.messages.RESTSendable;
import lombok.NonNull;

public record RegisterServerResponse(
    @NonNull String serverId,
    @NonNull Integer heartbeatIntervalSeconds
) implements RESTSendable {

}
