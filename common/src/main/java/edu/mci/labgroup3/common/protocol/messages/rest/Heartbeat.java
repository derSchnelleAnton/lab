package edu.mci.labgroup3.common.protocol.messages.rest;

import lombok.NonNull;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.RESTSendable;

public record Heartbeat(
    @NonNull GameState status,
    @NonNull Integer currentPlayers,
    @NonNull Integer maxPlayers
) implements RESTSendable {

}
