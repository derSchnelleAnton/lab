package edu.mci.labgroup3.gameserver.websocket;

import java.util.Optional;

import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;

/**
 * A received message that does not match the interface contract.
 *
 * <p>Implements RA-04.
 */
public class InvalidMessageException extends RuleViolationException {

    private final String messageType;

    /**
     * Creates the exception for a message without cause.
     *
     * @param message description sent to the client
     * @param messageType type of the received message, null if it was not readable
     */
    public InvalidMessageException(String message, String messageType) {
        super(ErrorCode.INVALID_COMMAND, message);
        this.messageType = messageType;
    }

    /**
     * Creates the exception for a message that could not be parsed.
     *
     * @param message description sent to the client
     * @param messageType type of the received message, null if it was not readable
     * @param cause parser exception
     */
    public InvalidMessageException(String message, String messageType, Throwable cause) {
        super(ErrorCode.INVALID_COMMAND, message, cause);
        this.messageType = messageType;
    }

    /**
     * Returns the type of the rejected message.
     *
     * @return message type, empty if it was not readable
     */
    public Optional<String> getMessageType() {
        return Optional.ofNullable(messageType);
    }
}
