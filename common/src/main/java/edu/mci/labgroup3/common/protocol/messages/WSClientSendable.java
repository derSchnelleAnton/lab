package edu.mci.labgroup3.common.protocol.messages;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Disconnect;
import edu.mci.labgroup3.common.protocol.messages.ws_client.MoveFigure;
import edu.mci.labgroup3.common.protocol.messages.ws_client.PassMove;
import edu.mci.labgroup3.common.protocol.messages.ws_client.PushTile;
import edu.mci.labgroup3.common.protocol.messages.ws_client.RematchRequest;
import edu.mci.labgroup3.common.protocol.messages.ws_client.SetAIMode;
import edu.mci.labgroup3.common.protocol.messages.ws_client.StartGame;
import edu.mci.labgroup3.common.protocol.messages.ws_client.UpdateLobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_client.UseBonus;

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "type",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Connect.class, name = Connect.TYPE),
    @JsonSubTypes.Type(value = Disconnect.class, name = Disconnect.TYPE),
    @JsonSubTypes.Type(value = MoveFigure.class, name = MoveFigure.TYPE),
    @JsonSubTypes.Type(value = PassMove.class, name = PassMove.TYPE),
    @JsonSubTypes.Type(value = PushTile.class, name = PushTile.TYPE),
    @JsonSubTypes.Type(value = RematchRequest.class, name = RematchRequest.TYPE),
    @JsonSubTypes.Type(value = SetAIMode.class, name = SetAIMode.TYPE),
    @JsonSubTypes.Type(value = StartGame.class, name = StartGame.TYPE),
    @JsonSubTypes.Type(value = UpdateLobbySettings.class, name = UpdateLobbySettings.TYPE),
    @JsonSubTypes.Type(value = UseBonus.class, name = UseBonus.TYPE)
})
public interface WSClientSendable extends Sendable {

    /**
     * Returns the type of the message as defined by the interface contract.
     *
     * @return value of the {@code type} field
     */
    String getType();
}
