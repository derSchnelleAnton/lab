package edu.mci.labgroup3.common.protocol.messages.rest;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.RESTSendable;

@Data 
public class Heartbeat implements RESTSendable {
    @NonNull private GameState status;
    @NonNull private Integer currentPlayers;
    @NonNull private Integer maxPlayers;
}
