package edu.mci.labgroup3.gameserver.websocket;

import java.util.Collection;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;

/**
 * The only place that serializes and sends messages of the game server.
 *
 * <p>Implements SCH-S-17 and SA-08.
 */
@Component
@RequiredArgsConstructor
public class MessageSender {

    private final ObjectMapper objectMapper;

    /**
     * Sends a message to one client.
     *
     * @param connection receiver
     * @param message message to send
     */
    public void send(ClientConnection connection, WSServerSendable message) {
        connection.send(objectMapper.writeValueAsString(message));
    }

    /**
     * Sends the same message to several clients.
     *
     * @param recipients receivers
     * @param message message to send
     */
    public void broadcast(Collection<ClientConnection> recipients, WSServerSendable message) {
        String json = objectMapper.writeValueAsString(message);
        recipients.forEach(connection -> connection.send(json));
    }

    /**
     * Sends an {@code ERROR} to the client that caused it.
     *
     * @param connection causer of the error
     * @param errorCode code of the error
     * @param message description of the error
     * @param correlationType type of the command that caused the error
     */
    public void sendError(ClientConnection connection, ErrorCode errorCode, @NonNull String message,
            String correlationType) {
        send(connection, new GameError(new GameError.ErrorData(errorCode, message, correlationType)));
    }
}
