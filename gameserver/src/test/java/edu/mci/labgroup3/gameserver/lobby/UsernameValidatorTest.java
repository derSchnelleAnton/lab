package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;

// TODO(SCRUM-63): length, allowed characters, trimming and error code wait for the decision of the team.
class UsernameValidatorTest {

    private final UsernameValidator validator = new UsernameValidator();

    @ParameterizedTest
    @ValueSource(ints = {3, 20})
    @DisplayName("SA-05: names with 3 and with 20 characters are accepted")
    void acceptsLengthLimits(int length) {
        String username = "a".repeat(length);

        assertThat(validator.normalize(username)).isEqualTo(username);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2, 21})
    @DisplayName("SA-05: names with fewer than 3 or more than 20 characters are rejected")
    void rejectsLengthOutsideLimits(int length) {
        assertRejected("a".repeat(length));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alice", "J\u00fcrgen", "player_1", "Anna-Lena", "Max Muster", "123"})
    @DisplayName("SA-05: letters, digits, inner spaces, underscore and hyphen are accepted")
    void acceptsAllowedCharacters(String username) {
        assertThat(validator.normalize(username)).isEqualTo(username);
    }

    @ParameterizedTest(name = "[{index}]")
    @ValueSource(strings = {"<b>Bob</b>", "Bob\tX", "Bob\nX", "Bob\u0000X", "Bob\u200bX", "Bob\u202eX",
        "Bob\uD83D\uDE00", "Bob;--", "Bob/X", "Bob\u115fX", "Bob\u1160X", "Bob\u3164X", "Bob\uffa0X"})
    @DisplayName("SA-05: markup, control characters, invisible characters, symbols and emoji are rejected")
    void rejectsForbiddenCharacters(String username) {
        assertRejected(username);
    }

    @Test
    @DisplayName("SA-05: spaces around the name are removed")
    void removesSurroundingSpaces() {
        assertThat(validator.normalize("  Bob ")).isEqualTo("Bob");
    }

    @ParameterizedTest
    @ValueSource(strings = {"   ", " ab "})
    @DisplayName("SA-05: surrounding spaces do not count towards the length")
    void rejectsNamePaddedWithSpaces(String username) {
        assertRejected(username);
    }

    private void assertRejected(String username) {
        RuleViolationException exception =
                catchThrowableOfType(RuleViolationException.class, () -> validator.normalize(username));

        assertThat(exception).isNotNull();
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
    }
}
