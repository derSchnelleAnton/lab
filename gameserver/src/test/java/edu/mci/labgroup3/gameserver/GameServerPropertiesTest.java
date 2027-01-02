package edu.mci.labgroup3.gameserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameServerPropertiesTest {

    @Test
    @DisplayName("SCH-C-01: the login window is 10 seconds unless configured otherwise")
    void usesTenSecondsByDefault() {
        GameServerProperties properties = new GameServerProperties(null, "1.0", "Hello");

        assertThat(properties.loginWindow()).isEqualTo(Duration.ofSeconds(10));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @DisplayName("SCH-C-01: a login window of zero or less is rejected")
    void rejectsNonPositiveWindow(long milliseconds) {
        Duration window = Duration.ofMillis(milliseconds);

        assertThatIllegalArgumentException().isThrownBy(() -> new GameServerProperties(window, "1.0", "Hello"));
    }
}
