package edu.mci.labgroup3.player_client.websocket;

import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;

public interface ConnectionListener {

    void onConnectAck(ConnectAck.ConnectAckData playerData);

    void onError(String errorCode);
}
