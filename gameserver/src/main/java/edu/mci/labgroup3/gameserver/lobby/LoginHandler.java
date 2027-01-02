package edu.mci.labgroup3.gameserver.lobby;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.LoginWindow;
import edu.mci.labgroup3.gameserver.websocket.CommandHandler;
import edu.mci.labgroup3.gameserver.websocket.MessageSender;

/**
 * Logs a player in with {@code CONNECT} and answers with {@code CONNECT_ACK}.
 *
 * <p>Implements FA-01, FA-06, SCH-C-01, SCH-S-02 and SA-02.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginHandler implements CommandHandler<Connect> {

    private final Lobby lobby;
    private final LoginWindow loginWindow;
    private final MessageSender messageSender;

    @Override
    public Class<Connect> getMessageClass() {
        return Connect.class;
    }

    @Override
    public void handle(ClientConnection connection, Connect message) {
        if (connection.getPlayerId().isPresent()) {
            throw new RuleViolationException(ErrorCode.INVALID_COMMAND, "You are already logged in.");
        }
        LobbyMember member = lobby.join(message.getData().getUsername());
        connection.assignPlayerId(member.getPlayerId());
        loginWindow.cancel(connection);
        // Only to this connection, because the message contains the secret token.
        messageSender.send(connection, new ConnectAck(new ConnectAck.ConnectAckData(member.getPlayerId(),
                member.getUsername(), member.getPlayerColor(), lobby.isAdmin(member.getPlayerId()),
                member.getIdentifierToken())));
        log.info("Player logged in: connection={}, player={}, username={}",
                connection.getId(), member.getPlayerId(), member.getUsername());
    }
}
