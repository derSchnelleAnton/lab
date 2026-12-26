package edu.mci.labgroup3.player_client.view;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ServerListViewTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({"LOBBY, status.lobby", "RUNNING, status.running", "UNKNOWN, status.unknown"})
    @DisplayName("FA-04: every server status maps to its own message key")
    void toStatusMessageKey_returnsKeyOfStatus(GameState status, String expectedKey) {
        String key = ServerListView.toStatusMessageKey(status);

        assertThat(key).isEqualTo(expectedKey);
    }

    @ParameterizedTest(name = "{0} of {1}")
    @CsvSource({"0, 4, '0 / 4'", "2, 4, '2 / 4'", "4, 4, '4 / 4'"})
    @DisplayName("FA-04: shows the player count as current / maximum")
    void toPlayerCountLabel_showsCurrentAndMaximumPlayers(int currentPlayers, int maxPlayers, String expectedLabel) {
        GetActiveServersResponse server = new GetActiveServersResponse(
                "srv-1", "MCI Arena #1", "192.168.1.100", 9000L, maxPlayers, currentPlayers, GameState.LOBBY);

        String label = ServerListView.toPlayerCountLabel(server);

        assertThat(label).isEqualTo(expectedLabel);
    }
}