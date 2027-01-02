package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IdentifierTokenGeneratorTest {

    /** 128 random bits need at least 22 characters in Base64. */
    private static final int MINIMUM_LENGTH = 22;

    private final IdentifierTokenGenerator generator = new IdentifierTokenGenerator();

    @Test
    @DisplayName("SA-02: every token is different")
    void generatesDistinctTokens() {
        List<String> tokens = Stream.generate(generator::generate).limit(1000).toList();

        assertThat(tokens).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("SA-02: a token is too long to be guessed")
    void generatesLongTokens() {
        assertThat(generator.generate()).hasSizeGreaterThanOrEqualTo(MINIMUM_LENGTH).doesNotContainAnyWhitespaces();
    }
}
