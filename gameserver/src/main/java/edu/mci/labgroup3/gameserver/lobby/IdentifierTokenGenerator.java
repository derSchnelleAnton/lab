package edu.mci.labgroup3.gameserver.lobby;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

/**
 * Creates the secret tokens that identify players when they reconnect.
 *
 * <p>Implements SA-02.
 */
@Component
public class IdentifierTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();

    /**
     * Creates a new token.
     *
     * @return unguessable token in URL-safe Base64 without padding
     */
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
