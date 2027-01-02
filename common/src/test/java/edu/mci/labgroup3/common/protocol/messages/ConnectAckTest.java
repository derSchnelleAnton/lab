package edu.mci.labgroup3.common.protocol.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;

class ConnectAckTest {

    private static final String TOKEN = "secret-token";
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final ConnectAck message = new ConnectAck(
            new ConnectAck.ConnectAckData("p-101", "Alice", PlayerColor.RED, true, TOKEN));

    @Test
    @DisplayName("SA-07: the text form of CONNECT_ACK, as used in logs, does not contain the token")
    void hidesTokenInToString() {
        assertFalse(message.toString().contains(TOKEN));
    }

    @Test
    @DisplayName("SCH-S-02: the JSON of CONNECT_ACK contains the token")
    void sendsTokenInJson() {
        String json = MAPPER.writeValueAsString(message);

        assertEquals(TOKEN, MAPPER.readTree(json).path("data").path("identifierToken").asString());
    }
}
