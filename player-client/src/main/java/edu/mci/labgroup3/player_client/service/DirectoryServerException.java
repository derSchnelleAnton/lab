package edu.mci.labgroup3.player_client.service;

import org.springframework.http.HttpStatusCode;

/**
 * Thrown when the directory server answers with an error status.
 * Carries the HTTP status and the error description from the response body.
 */
public class DirectoryServerException extends RuntimeException {

    private final HttpStatusCode status;

    public DirectoryServerException(HttpStatusCode status, String description) {
        super("Directory-Server answered with " + status + ": " + description);
        this.status = status;
    }

    public HttpStatusCode getStatus() {
        return status;
    }
}
