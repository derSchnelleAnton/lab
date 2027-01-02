package edu.mci.labgroup3.gameserver.websocket;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;

/**
 * Executes one kind of client command. Implementations are registered as beans.
 *
 * <p>Implements SA-08.
 *
 * @param <T> message class of the command
 */
public interface CommandHandler<T extends WSClientSendable> {

    /**
     * Names the command this handler executes.
     *
     * @return message class
     */
    Class<T> getMessageClass();

    /**
     * Executes a command. The caller holds the state lock.
     *
     * @param connection sender of the command
     * @param message the command
     * @throws edu.mci.labgroup3.common.domain.RuleViolationException if the command breaks a rule
     */
    void handle(ClientConnection connection, T message);
}
