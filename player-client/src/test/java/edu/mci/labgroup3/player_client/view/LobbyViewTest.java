package edu.mci.labgroup3.player_client.view;

import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LobbyViewTest {

    private static final String ADMIN_ID = "player-1";
    private static final String PLAYER_ID = "player-2";

    // ---------- Admin check (settings form) ----------

    @Test
    @DisplayName("the admin may edit the settings")
    void isAdmin_acceptsAdmin() {
        boolean isAdmin = LobbyView.isAdmin(lobbyState(true), ADMIN_ID);

        assertThat(isAdmin).isTrue();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @NullSource
    @ValueSource(strings = {PLAYER_ID, "unknown-player"})
    @DisplayName("normal and unknown players may not edit the settings")
    void isAdmin_rejectsOtherPlayers(String playerId) {
        boolean isAdmin = LobbyView.isAdmin(lobbyState(true), playerId);

        assertThat(isAdmin).isFalse();
    }

    @Test
    @DisplayName("nobody is admin in an empty lobby")
    void isAdmin_rejectsEmptyLobby() {
        LobbyState.LobbyStateData emptyLobby = new LobbyState.LobbyStateData(List.of(), false);

        boolean isAdmin = LobbyView.isAdmin(emptyLobby, ADMIN_ID);

        assertThat(isAdmin).isFalse();
    }

    // ---------- Start button ----------

    @ParameterizedTest(name = "{0}, canStart={1} -> {2}")
    @CsvSource({
            ADMIN_ID + ", true, true",
            ADMIN_ID + ", false, false",
            PLAYER_ID + ", true, false",
            PLAYER_ID + ", false, false"})
    @DisplayName("only the admin can start, and only if the server allows it")
    void canStartGame_requiresAdminAndCanStart(String playerId, boolean canStart, boolean expected) {
        boolean canStartGame = LobbyView.canStartGame(lobbyState(canStart), playerId);

        assertThat(canStartGame).isEqualTo(expected);
    }

    // ---------- Error messages ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "NOT_ADMIN", "INVALID_CONFIG", "NOT_ENOUGH_PLAYERS", "GAME_ALREADY_STARTED", "GENERAL_ERROR"})
    @DisplayName("a known error code maps to its own message key")
    void toErrorMessageKey_knownCode_returnsKeyOfCode(String code) {
        String key = LobbyView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("lobby-view.error." + code);
    }

    @ParameterizedTest(name = "\"{0}\"")
    @NullSource
    @EmptySource
    @ValueSource(strings = {"DOES_NOT_EXIST"})
    @DisplayName("an unknown error code maps to the generic message key")
    void toErrorMessageKey_unknownCode_returnsGenericKey(String code) {
        String key = LobbyView.toErrorMessageKey(code);

        assertThat(key).isEqualTo("lobby-view.error.GENERAL_ERROR");
    }

    // ---------- Test data ----------

    private static LobbyState.LobbyStateData lobbyState(boolean canStart) {
        return new LobbyState.LobbyStateData(
                List.of(player(ADMIN_ID, "Anna", true), player(PLAYER_ID, "Ben", false)), canStart);
    }

    private static LobbyState.LobbyStateData.Player player(String playerId, String username, boolean isAdmin) {
        return new LobbyState.LobbyStateData.Player(
                playerId, username, PlayerColor.values()[0], true, false, isAdmin);
    }
}