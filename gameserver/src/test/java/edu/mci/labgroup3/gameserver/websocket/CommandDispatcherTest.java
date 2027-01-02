package edu.mci.labgroup3.gameserver.websocket;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.web.socket.CloseStatus;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.ClientMessages;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.StateLock;

class CommandDispatcherTest {

    private final MessageReader reader = new MessageReader(JsonMapper.builder().build());
    private final MessageSender sender = mock(MessageSender.class);
    private final CommandDispatcher dispatcher = new CommandDispatcher(sender, new StateLock(), List.of());

    static Stream<Arguments> commandsThatNeedALogin() {
        return Stream.of(
                arguments("DISCONNECT", ClientMessages.disconnect()),
                arguments("MOVE_FIGURE", ClientMessages.moveFigure()),
                arguments("PASS_MOVE", ClientMessages.passMove()),
                arguments("PUSH_TILE", ClientMessages.pushTile()),
                arguments("REMATCH_REQUEST", ClientMessages.rematchRequest()),
                arguments("SET_AI_MODE", ClientMessages.setAiMode()),
                arguments("START_GAME", ClientMessages.startGame()),
                arguments("UPDATE_LOBBY_SETTINGS", ClientMessages.updateLobbySettings()),
                arguments("USE_BONUS", ClientMessages.useBonus()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("commandsThatNeedALogin")
    @DisplayName("SCH-S-17: a command before the login is answered with PLAYER_NOT_CONNECTED")
    void rejectsCommandsBeforeLogin(String type, String json) {
        ClientConnection connection = mock(ClientConnection.class);
        when(connection.getPlayerId()).thenReturn(Optional.empty());
        when(connection.isOpen()).thenReturn(true);

        dispatcher.dispatch(connection, reader.read(json));

        verify(sender).sendError(eq(connection), eq(ErrorCode.PLAYER_NOT_CONNECTED), anyString(), eq(type));
        verify(connection, never()).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("SCH-C-01: a CONNECT that arrives after the connection was closed is not executed")
    @SuppressWarnings("unchecked")
    void ignoresCommandsOfClosedConnection() {
        CommandHandler<Connect> connectHandler = mock(CommandHandler.class);
        when(connectHandler.getMessageClass()).thenReturn(Connect.class);
        ClientConnection connection = mock(ClientConnection.class);
        when(connection.getPlayerId()).thenReturn(Optional.empty());
        when(connection.isOpen()).thenReturn(false);
        CommandDispatcher dispatcherWithLogin =
                new CommandDispatcher(sender, new StateLock(), List.of(connectHandler));

        dispatcherWithLogin.dispatch(connection, reader.read(ClientMessages.connect()));

        verify(connectHandler, never()).handle(any(), any());
    }
}
