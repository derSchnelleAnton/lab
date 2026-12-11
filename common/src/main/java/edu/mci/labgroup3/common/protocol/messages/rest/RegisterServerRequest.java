package edu.mci.labgroup3.common.protocol.messages.rest;

import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.RESTSendable;

public record RegisterServerRequest(
    @NonNull String name,
    @NonNull String host,
    @NonNull Integer port,
    @NonNull Integer maxPlayers
) implements RESTSendable {

}
