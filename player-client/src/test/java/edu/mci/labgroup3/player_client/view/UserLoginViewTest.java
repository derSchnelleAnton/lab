package edu.mci.labgroup3.player_client.view;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class UserLoginViewTest {

    // ---------- Username validation (FA-05, SA-05) ----------

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"abc", "Alice", "12345678901234567890"})
    @DisplayName("SA-05: accepts names with 3 to 20 characters")
    void isValidName_acceptsNamesWithinLimits(String name) {
        boolean isValid = UserLoginView.isValidName(name);

        assertThat(isValid).isTrue();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @EmptySource
    @ValueSource(strings = {"a", "ab", "123456789012345678901"})
    @DisplayName("SA-05: rejects empty names and names outside 3 to 20 characters")
    void isValidName_rejectsNamesOutsideLimits(String name) {
        boolean isValid = UserLoginView.isValidName(name);

        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("SA-05: ignores surrounding whitespace when counting characters")
    void isValidName_countsWithoutSurroundingWhitespace() {
        boolean isValid = UserLoginView.isValidName("  abc  ");

        assertThat(isValid).isTrue();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"     ", "  ab  "})
    @DisplayName("SA-05: rejects names that are too short after removing surrounding whitespace")
    void isValidName_rejectsTooShortNamesAfterTrimming(String name) {
        boolean isValid = UserLoginView.isValidName(name);

        assertThat(isValid).isFalse();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"Ärger-Öl", "Eva Marie", "a_b", "x!?"})
    @DisplayName("FA-05: does not restrict the characters, only the length")
    void isValidName_acceptsAnyCharacters(String name) {
        boolean isValid = UserLoginView.isValidName(name);

        assertThat(isValid).isTrue();
    }

    // ---------- Error messages (FA-06) ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "LOBBY_FULL", "USERNAME_TAKEN", "GAME_ALREADY_STARTED",
            "CONNECTION_FAILED", "CONNECTION_CLOSED", "CONNECT_TIMEOUT", "SEND_FAILED", "INVALID_MESSAGE"})
    @DisplayName("FA-06: a known error code maps to its own message key")
    void toErrorMessageKey_knownCode_returnsKeyOfCode(String code) {
        String key = UserLoginView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("user-login-view.error." + code);
    }

    @ParameterizedTest(name = "{0}")
    @NullSource
    @ValueSource(strings = {"GENERAL_ERROR", "INVALID_COMMAND", "SOMETHING_NEW"})
    @DisplayName("FA-06: an unknown error code maps to the generic message key")
    void toErrorMessageKey_unknownCode_returnsGenericKey(String code) {
        String key = UserLoginView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("user-login-view.error.UNKNOWN");
    }
}