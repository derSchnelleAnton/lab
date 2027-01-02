package edu.mci.labgroup3.gameserver.websocket;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.StateLock;

/**
 * Passes client commands to their handlers, one at a time.
 *
 * <p>Implements SCH-S-17, RA-04 and SA-01.
 */
@Slf4j
@Component
public class CommandDispatcher {

    private final MessageSender messageSender;
    private final StateLock stateLock;
    private final Map<Class<?>, CommandHandler<?>> handlers;

    /**
     * Creates the dispatcher.
     *
     * @param messageSender sender for errors
     * @param stateLock lock for state changes
     * @param commandHandlers all handlers, at most one per message class
     * @throws IllegalStateException if two handlers name the same message class
     */
    public CommandDispatcher(MessageSender messageSender, StateLock stateLock,
            List<CommandHandler<?>> commandHandlers) {
        this.messageSender = messageSender;
        this.stateLock = stateLock;
        this.handlers = commandHandlers.stream()
                .collect(Collectors.toUnmodifiableMap(CommandHandler::getMessageClass, Function.identity()));
    }

    /**
     * Executes a command or answers its sender with an {@code ERROR}. Commands of a closing connection are
     * discarded.
     *
     * @param connection sender of the command
     * @param message the command
     */
    public void dispatch(ClientConnection connection, WSClientSendable message) {
        stateLock.execute(() -> dispatchLocked(connection, message));
    }

    private void dispatchLocked(ClientConnection connection, WSClientSendable message) {
        // A command can arrive after the login window or an error has closed the connection.
        if (!connection.isOpen()) {
            log.warn("Command discarded, connection is closing: connection={}, player={}, type={}",
                    connection.getId(), connection.getPlayerId().orElse("-"), message.getType());
            return;
        }
        if (connection.getPlayerId().isEmpty() && !(message instanceof Connect)) {
            reject(connection, message, ErrorCode.PLAYER_NOT_CONNECTED, "You are not logged in yet.");
            return;
        }
        CommandHandler<?> handler = handlers.get(message.getClass());
        if (handler == null) {
            // TODO(SCRUM-63): register the handler for CONNECT; later tickets add the other commands.
            reject(connection, message, ErrorCode.GENERAL_ERROR, "This command is not supported yet.");
            return;
        }
        try {
            invoke(handler, connection, message);
        } catch (RuleViolationException exception) {
            reject(connection, message, exception.getErrorCode(), exception.getMessage());
        }
    }

    private <T extends WSClientSendable> void invoke(CommandHandler<T> handler, ClientConnection connection,
            WSClientSendable message) {
        handler.handle(connection, handler.getMessageClass().cast(message));
    }

    private void reject(ClientConnection connection, WSClientSendable message, ErrorCode errorCode, String reason) {
        log.warn("Command rejected: connection={}, player={}, type={}, code={}",
                connection.getId(), connection.getPlayerId().orElse("-"), message.getType(), errorCode);
        messageSender.sendError(connection, errorCode, String.valueOf(reason), message.getType());
    }
}
