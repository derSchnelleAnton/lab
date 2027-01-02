package edu.mci.labgroup3.gameserver.lobby;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;

/**
 * Checks the names players choose. The rule for length and characters is an assumption until the team decides it.
 *
 * <p>Implements SA-05.
 */
@Component
public class UsernameValidator {

    private static final int MIN_LENGTH = 3;
    private static final int MAX_LENGTH = 20;
    /** Some fillers count as letters although they are invisible, so they are excluded explicitly. */
    private static final String ALLOWED_CHARACTER = "[\\p{L}\\p{Nd} _\\-&&[^\\u115F\\u1160\\u3164\\uFFA0]]";
    private static final Pattern VALID_USERNAME =
            Pattern.compile(ALLOWED_CHARACTER + "{" + MIN_LENGTH + "," + MAX_LENGTH + "}");
    private static final String REJECTION = "The username must have " + MIN_LENGTH + " to " + MAX_LENGTH
            + " characters: letters, digits, spaces, underscore or hyphen.";

    /**
     * Removes surrounding spaces and checks the remaining name.
     *
     * @param username name as sent by the client
     * @return the name without surrounding spaces
     * @throws RuleViolationException with {@code INVALID_COMMAND} if the name is not allowed
     */
    public String normalize(String username) {
        String trimmed = removeSurroundingSpaces(username);
        if (!VALID_USERNAME.matcher(trimmed).matches()) {
            throw new RuleViolationException(ErrorCode.INVALID_COMMAND, REJECTION);
        }
        return trimmed;
    }

    /** Only spaces are removed: tabs and line breaks are not allowed anywhere in a name. */
    private String removeSurroundingSpaces(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && text.charAt(start) == ' ') {
            start++;
        }
        while (end > start && text.charAt(end - 1) == ' ') {
            end--;
        }
        return text.substring(start, end);
    }
}
