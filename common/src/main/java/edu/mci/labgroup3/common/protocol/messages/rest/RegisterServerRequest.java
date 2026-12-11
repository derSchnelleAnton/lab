package edu.mci.labgroup3.common.protocol.messages.rest;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.RESTSendable;

@Data
public class RegisterServerRequest implements RESTSendable {
    @NonNull private String name;
    @NonNull private String host;
    @NonNull private Integer port;
    @NonNull private Integer maxPlayers;
}
