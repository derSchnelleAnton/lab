package edu.mci.labgroup3.common.protocol.messages.rest;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.RESTSendable;
import lombok.NonNull;

public record GetActiveServersResponse(
    @NonNull String serverId,
    @NonNull String name,
    @NonNull String host,
    @NonNull Long port,
    @NonNull Integer maxPlayers,
    @NonNull Integer currentPlayers,
    @NonNull GameState status
) implements RESTSendable {

}
