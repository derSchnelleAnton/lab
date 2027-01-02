package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.common.domain.GameConfig;
import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;

class LobbyTest {

    private static final List<String> USERNAMES = List.of("Alice", "Bob", "Carol", "Dave");

    private final Lobby lobby = lobbyFor(4);

    @Test
    @DisplayName("SCH-S-02: four players get different ids, colours and tokens")
    void assignsDistinctIdentities() {
        List<LobbyMember> members = USERNAMES.stream().map(lobby::join).toList();

        assertThat(members).extracting(LobbyMember::getPlayerId).doesNotHaveDuplicates().doesNotContainNull();
        assertThat(members).extracting(LobbyMember::getPlayerColor).doesNotHaveDuplicates().doesNotContainNull();
        assertThat(members).extracting(LobbyMember::getIdentifierToken).doesNotHaveDuplicates().doesNotContainNull();
    }

    @Test
    @DisplayName("FA-06: a new member is stored with its name and counts as connected")
    void storesMember() {
        LobbyMember alice = lobby.join("Alice");

        assertThat(lobby.getMembers()).containsExactly(alice);
        assertThat(alice.getUsername()).isEqualTo("Alice");
        assertThat(alice.isConnected()).isTrue();
    }

    @Test
    @DisplayName("SA-02: the public player id reveals nothing about the secret token")
    void keepsTokenIndependentOfPlayerId() {
        LobbyMember alice = lobby.join("Alice");

        assertThat(alice.getIdentifierToken()).doesNotContain(alice.getPlayerId());
        assertThat(alice.getPlayerId()).doesNotContain(alice.getIdentifierToken());
    }

    @Test
    @DisplayName("SCH-S-02: only the first member is admin")
    void makesFirstMemberAdmin() {
        List<LobbyMember> members = USERNAMES.stream().map(lobby::join).toList();

        assertThat(members).extracting(member -> lobby.isAdmin(member.getPlayerId()))
                .containsExactly(true, false, false, false);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4})
    @DisplayName("FA-37: the lobby accepts maxPlayers members and rejects the next one with LOBBY_FULL")
    void rejectsPlayerBeyondCapacity(int maxPlayers) {
        Lobby smallLobby = lobbyFor(maxPlayers);
        USERNAMES.stream().limit(maxPlayers).forEach(smallLobby::join);

        ErrorCode errorCode = rejectionOf(smallLobby, "Eve");

        assertThat(errorCode).isEqualTo(ErrorCode.LOBBY_FULL);
        assertThat(smallLobby.getMembers()).hasSize(maxPlayers);
    }

    @Test
    @DisplayName("SA-05: a name that is already taken is rejected with USERNAME_TAKEN")
    void rejectsTakenName() {
        lobby.join("Alice");

        assertThat(rejectionOf(lobby, "Alice")).isEqualTo(ErrorCode.USERNAME_TAKEN);
    }

    // TODO(SCRUM-63): case and trimming wait for the decision of the team.
    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", " Alice "})
    @DisplayName("SA-05: a name that differs only in case or surrounding spaces counts as taken")
    void rejectsSimilarName(String username) {
        lobby.join("Alice");

        assertThat(rejectionOf(lobby, username)).isEqualTo(ErrorCode.USERNAME_TAKEN);
    }

    @Test
    @DisplayName("SA-05: the name of a member without a connection stays taken")
    void keepsNameOfDisconnectedMember() {
        LobbyMember alice = lobby.join("Alice");
        lobby.markDisconnected(alice.getPlayerId());

        assertThat(rejectionOf(lobby, "Alice")).isEqualTo(ErrorCode.USERNAME_TAKEN);
        assertThat(alice.isConnected()).isFalse();
    }

    @Test
    @DisplayName("FA-37: a member without a connection keeps its seat")
    void keepsSeatOfDisconnectedMember() {
        Lobby smallLobby = lobbyFor(2);
        LobbyMember alice = smallLobby.join("Alice");
        smallLobby.join("Bob");
        smallLobby.markDisconnected(alice.getPlayerId());

        assertThat(rejectionOf(smallLobby, "Carol")).isEqualTo(ErrorCode.LOBBY_FULL);
    }

    @Test
    @DisplayName("FA-06: joining a running game is rejected with GAME_ALREADY_STARTED")
    void rejectsJoinAfterStart() {
        lobby.join("Alice");
        lobby.join("Bob");
        lobby.startGame();

        assertThat(rejectionOf(lobby, "Carol")).isEqualTo(ErrorCode.GAME_ALREADY_STARTED);
    }

    @Test
    @DisplayName("FA-06: a running game is reported before a full lobby or a taken name")
    void reportsRunningGameFirst() {
        Lobby smallLobby = lobbyFor(2);
        smallLobby.join("Alice");
        smallLobby.join("Bob");
        smallLobby.startGame();

        assertThat(rejectionOf(smallLobby, "Alice")).isEqualTo(ErrorCode.GAME_ALREADY_STARTED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alice", "x"})
    @DisplayName("FA-37: a full lobby is reported before a taken or invalid name")
    void reportsFullLobbyBeforeName(String username) {
        Lobby smallLobby = lobbyFor(2);
        smallLobby.join("Alice");
        smallLobby.join("Bob");

        assertThat(rejectionOf(smallLobby, username)).isEqualTo(ErrorCode.LOBBY_FULL);
    }

    @Test
    @DisplayName("SA-01: a rejected login uses up neither a seat nor a colour")
    void rejectionChangesNothing() {
        lobby.join("Alice");
        rejectionOf(lobby, "Alice");
        rejectionOf(lobby, "x");

        List<LobbyMember> others = Stream.of("Bob", "Carol", "Dave").map(lobby::join).toList();

        assertThat(others).hasSize(3);
        assertThat(lobby.getMembers()).extracting(LobbyMember::getPlayerColor).doesNotHaveDuplicates().hasSize(4);
    }

    @Test
    @DisplayName("SA-07: the text form of a member, as used in logs, does not contain the token")
    void hidesTokenInToString() {
        LobbyMember alice = lobby.join("Alice");

        assertThat(alice.toString()).doesNotContain(alice.getIdentifierToken());
    }

    private static ErrorCode rejectionOf(Lobby lobby, String username) {
        RuleViolationException exception =
                catchThrowableOfType(RuleViolationException.class, () -> lobby.join(username));
        assertThat(exception).as("join of \"%s\" must be rejected", username).isNotNull();
        return exception.getErrorCode();
    }

    private static Lobby lobbyFor(int maxPlayers) {
        GameConfig config = new GameConfig(7, 7, maxPlayers, 6, 1800, 60, 3);
        return new Lobby(config, new UsernameValidator(), new IdentifierTokenGenerator());
    }
}
