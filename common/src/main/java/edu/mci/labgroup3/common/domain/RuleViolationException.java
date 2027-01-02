package edu.mci.labgroup3.common.domain;

import lombok.Getter;

import edu.mci.labgroup3.common.model.ErrorCode;

/**
 * A violation of a game or protocol rule that reaches the client as an {@code ERROR} message.
 *
 * <p>Implements SCH-S-17.
 */
@Getter
public class RuleViolationException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * Creates a rule violation.
     *
     * @param errorCode code sent to the client
     * @param message description sent to the client
     */
    public RuleViolationException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Creates a rule violation that was caused by another exception.
     *
     * @param errorCode code sent to the client
     * @param message description sent to the client
     * @param cause exception that led to this violation
     */
    public RuleViolationException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}
