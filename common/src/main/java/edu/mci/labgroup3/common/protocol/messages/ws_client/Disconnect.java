package edu.mci.labgroup3.common.protocol.messages.ws_client;

import lombok.Data;
import lombok.NonNull;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;

@Data
public class Disconnect implements WSClientSendable {
    public static final String TYPE = "DISCONNECT";

    private String type = TYPE;
    @NonNull private EmptyData data;
}
