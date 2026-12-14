package edu.mci.labgroup3.gameserver.service;

import org.springframework.http.HttpStatusCode;

/**
 * Thrown when the directory server answers with an error.
 * Contains the HTTP status and the error code from the response body
 * (INVALID_API_KEY, SERVER_ACCESS_DENIED, INVALID_CONFIG or SERVER_NOT_FOUND).
 */
public class DirectoryServerException extends RuntimeException {

    private final HttpStatusCode status;

    public DirectoryServerException(HttpStatusCode status, String errorCode) {
        super("Directory-Server answered with " + status + ": " + errorCode);
        this.status = status;
    }

    public HttpStatusCode getStatus() {
        return status;
    }
}
