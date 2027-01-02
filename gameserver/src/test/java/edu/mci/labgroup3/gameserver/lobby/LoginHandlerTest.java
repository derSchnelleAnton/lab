package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import edu.mci.labgroup3.common.domain.GameConfig;
import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.LoginWindow;
import edu.mci.labgroup3.gameserver.websocket.MessageSender;

class LoginHandlerTest {

    private final Lobby lobby = new Lobby(
            new GameConfig(7, 7, 4, 6, 1800, 60, 3), new UsernameValidator(), new IdentifierTokenGenerator());
    private final LoginWindow loginWindow = mock(LoginWindow.class);
    private final MessageSender sender = mock(MessageSender.class);
    private final ClientConnection connection = mock(ClientConnection.class);
    private final LoginHandler handler = new LoginHandler(lobby, loginWindow, sender);

    @BeforeEach
    void openConnectionWithoutLogin() {
        when(connection.getPlayerId()).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("SCH-S-02: CONNECT_ACK carries id, name, colour, admin flag and token of the new member")
    void sendsAllFieldsInAck() {
        handler.handle(connection, connect("Alice"));

        ArgumentCaptor<ConnectAck> ack = ArgumentCaptor.forClass(ConnectAck.class);
        verify(sender).send(eq(connection), ack.capture());
        LobbyMember alice = lobby.getMembers().getFirst();
        assertThat(ack.getValue().getData()).isEqualTo(new ConnectAck.ConnectAckData(
                alice.getPlayerId(), "Alice", alice.getPlayerColor(), true, alice.getIdentifierToken()));
    }

    @Test
    @DisplayName("SA-02: CONNECT_ACK with the token is never broadcast")
    void neverBroadcastsAck() {
        handler.handle(connection, connect("Alice"));

        verify(sender, never()).broadcast(any(), isA(ConnectAck.class));
    }

    @Test
    @DisplayName("SCH-C-01: a successful login binds the connection to the player and ends the login window")
    void bindsConnectionAndEndsWindow() {
        handler.handle(connection, connect("Alice"));

        verify(connection).assignPlayerId(lobby.getMembers().getFirst().getPlayerId());
        verify(loginWindow).cancel(connection);
    }

    @Test
    @DisplayName("SCH-C-01: a rejected login leaves the connection unbound and the login window running")
    void keepsWindowAfterRejection() {
        lobby.join("Alice");

        RuleViolationException exception = catchThrowableOfType(
                RuleViolationException.class, () -> handler.handle(connection, connect("Alice")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.USERNAME_TAKEN);
        verify(connection, never()).assignPlayerId(anyString());
        verify(loginWindow, never()).cancel(any());
    }

    // TODO(SCRUM-63): the error code waits for the answer of the interface representative.
    @Test
    @DisplayName("SCH-C-01: a second CONNECT of a logged-in player is rejected and creates no second member")
    void rejectsSecondConnect() {
        LobbyMember alice = lobby.join("Alice");
        when(connection.getPlayerId()).thenReturn(Optional.of(alice.getPlayerId()));

        RuleViolationException exception = catchThrowableOfType(
                RuleViolationException.class, () -> handler.handle(connection, connect("Bob")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
        assertThat(lobby.getMembers()).containsExactly(alice);
    }

    private static Connect connect(String username) {
        return new Connect(new Connect.ConnectData(username));
    }
}
