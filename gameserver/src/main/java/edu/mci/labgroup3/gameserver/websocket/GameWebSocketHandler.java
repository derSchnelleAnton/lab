package edu.mci.labgroup3.gameserver.websocket;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import edu.mci.labgroup3.gameserver.GameServerProperties;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.ConnectionLossListener;
import edu.mci.labgroup3.gameserver.connection.ConnectionRegistry;
import edu.mci.labgroup3.gameserver.connection.LoginWindow;
import edu.mci.labgroup3.gameserver.connection.StateLock;

/**
 * System boundary for the WebSocket connections of the clients.
 *
 * <p>Implements SCH-S-01, SCH-S-17, FA-06, KA-01, RA-04 and SA-01.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GameWebSocketHandler extends AbstractWebSocketHandler {

    private static final String UNKNOWN_TYPE = "UNKNOWN";
    private static final int MAX_LOGGED_TYPE_LENGTH = 40;

    private final ConnectionRegistry connectionRegistry;
    private final MessageReader messageReader;
    private final MessageSender messageSender;
    private final CommandDispatcher commandDispatcher;
    private final LoginWindow loginWindow;
    private final GameServerProperties properties;
    private final Clock gameServerClock;
    private final StateLock stateLock;
    private final ConnectionLossListener connectionLossListener;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        ClientConnection connection = new ClientConnection(session);
        connectionRegistry.add(connection);
        loginWindow.start(connection);
        OffsetDateTime serverTime = OffsetDateTime.now(gameServerClock.withZone(ZoneOffset.UTC));
        messageSender.send(connection, new ServerInfo(
                new ServerInfo.ServerInfoData(properties.serverVersion(), serverTime, properties.motd())));
        log.info("Client connected: connection={}", connection.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        connectionRegistry.findById(session.getId())
                .ifPresent(connection -> process(connection, message.getPayload()));
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        connectionRegistry.findById(session.getId()).ifPresent(connection -> {
            log.warn("Binary message rejected: connection={}", connection.getId());
            messageSender.sendError(connection, ErrorCode.INVALID_COMMAND,
                    "Only text messages are supported.", UNKNOWN_TYPE);
        });
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.info("Transport error: connection={}, reason={}", session.getId(), exception.toString());
        release(session.getId(), CloseStatus.SERVER_ERROR);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("Client disconnected: connection={}, status={}", session.getId(), status.getCode());
        release(session.getId(), CloseStatus.NORMAL);
    }

    private void release(String connectionId, CloseStatus status) {
        connectionRegistry.remove(connectionId).ifPresent(connection -> {
            loginWindow.cancel(connection);
            // Closed before the report: a CONNECT still waiting for the state lock then finds a closed
            // connection and cannot create a player that would never be marked as disconnected.
            connection.close(status);
            stateLock.execute(() -> connectionLossListener.onConnectionLost(connection));
        });
    }

    /** The payload is never logged, because CONNECT can contain a token. */
    private void process(ClientConnection connection, String payload) {
        String correlationType = UNKNOWN_TYPE;
        try {
            WSClientSendable message = messageReader.read(payload);
            correlationType = message.getType();
            commandDispatcher.dispatch(connection, message);
        } catch (InvalidMessageException exception) {
            String messageType = exception.getMessageType().orElse(UNKNOWN_TYPE);
            log.warn("Invalid message rejected: connection={}, type={}, code={}",
                    connection.getId(), toLoggableType(messageType), exception.getErrorCode());
            messageSender.sendError(connection, exception.getErrorCode(), exception.getMessage(), messageType);
        } catch (RuntimeException exception) {
            log.error("Unexpected error: connection={}, type={}", connection.getId(), correlationType, exception);
            messageSender.sendError(connection, ErrorCode.GENERAL_ERROR,
                    "Unexpected server error.", correlationType);
        }
    }

    /** The type of an invalid message is free text of the client and must not forge log lines. */
    private String toLoggableType(String messageType) {
        String singleLine = messageType.replaceAll("[^A-Za-z0-9_]", "?");
        return singleLine.substring(0, Math.min(singleLine.length(), MAX_LOGGED_TYPE_LENGTH));
    }
}
