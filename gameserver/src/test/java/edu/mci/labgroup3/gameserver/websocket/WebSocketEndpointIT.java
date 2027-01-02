package edu.mci.labgroup3.gameserver.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.awaitility.Awaitility.await;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.WebSocketHttpHeaders;
import tools.jackson.databind.JsonNode;

import edu.mci.labgroup3.common.protocol.messages.ClientMessages;
import edu.mci.labgroup3.gameserver.connection.ConnectionRegistry;
import edu.mci.labgroup3.gameserver.test_support.WebSocketTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "gameserver.login-window=60s",
    "gameserver.server-version=9.8.7",
    "gameserver.motd=Welcome to the test"
})
class WebSocketEndpointIT {

    private static final int ONE_MEGABYTE = 1024 * 1024;

    @LocalServerPort
    private int port;

    @Autowired
    private ConnectionRegistry registry;

    @Test
    @DisplayName("SCH-S-01: SERVER_INFO is the first message and carries version, UTC time and motd")
    void sendsServerInfoFirst() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            JsonNode message = client.nextMessage();

            assertThat(message.path("type").asString()).isEqualTo("SERVER_INFO");
            assertThat(message.path("data").path("serverVersion").asString()).isEqualTo("9.8.7");
            assertThat(message.path("data").path("motd").asString()).isEqualTo("Welcome to the test");
            assertThat(message.path("data").path("serverTime").asString()).endsWith("Z");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 6})
    @DisplayName("SCH-S-01: every connection gets its own SERVER_INFO and stays open")
    void holdsConnections(int count) throws Exception {
        List<WebSocketTestClient> clients = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
                clients.add(WebSocketTestClient.connect(port));
            }

            for (WebSocketTestClient client : clients) {
                assertThat(client.nextMessage().path("type").asString()).isEqualTo("SERVER_INFO");
            }
            assertThat(clients).allMatch(WebSocketTestClient::isOpen).allMatch(WebSocketTestClient::hasNoMessage);
        } finally {
            for (WebSocketTestClient client : clients) {
                client.close();
            }
        }
    }

    @Test
    @DisplayName("SCH-S-17: a command before the login is answered only to its sender")
    void rejectsCommandBeforeLogin() throws Exception {
        try (WebSocketTestClient sender = connectAndReadServerInfo();
                WebSocketTestClient other = connectAndReadServerInfo()) {
            sender.send(ClientMessages.startGame());

            assertError(sender.nextMessage(), "PLAYER_NOT_CONNECTED", "START_GAME");
            assertThat(sender.isOpen()).isTrue();
            assertThat(other.hasNoMessage()).isTrue();
        }
    }

    @Test
    @DisplayName("RA-04: the connection stays usable after broken JSON and a binary message")
    void survivesInvalidMessages() throws Exception {
        try (WebSocketTestClient client = connectAndReadServerInfo()) {
            client.send("{bad");
            assertThat(errorCode(client.nextMessage())).isEqualTo("INVALID_COMMAND");

            client.sendBinary(new byte[] {1, 2, 3});
            assertThat(errorCode(client.nextMessage())).isEqualTo("INVALID_COMMAND");

            client.send(ClientMessages.passMove());
            assertError(client.nextMessage(), "PLAYER_NOT_CONNECTED", "PASS_MOVE");
        }
    }

    @Test
    @DisplayName("SA-01: an oversized message ends only the connection of its sender")
    void survivesOversizedFrame() throws Exception {
        try (WebSocketTestClient attacker = connectAndReadServerInfo();
                WebSocketTestClient other = connectAndReadServerInfo()) {
            // The server may close the connection while the client is still sending, which fails the send.
            catchThrowable(() -> attacker.send(ClientMessages.connect("a".repeat(ONE_MEGABYTE))));

            attacker.awaitClose();
            assertStillServed(other);
            connectAndReadServerInfo().close();
        }
    }

    @Test
    @DisplayName("SA-01: a connection lost without a close message is cleaned up, the others keep working")
    void survivesAbruptClose() throws Exception {
        try (WebSocketTestClient other = connectAndReadServerInfo()) {
            await().until(() -> registry.findAll().size() == 1);

            try (Socket socket = openRawWebSocket()) {
                await().until(() -> registry.findAll().size() == 2);
                // Linger 0 resets the TCP connection instead of closing it properly.
                socket.setSoLinger(true, 0);
            }

            await().until(() -> registry.findAll().size() == 1);
            assertStillServed(other);
        }
    }

    @Test
    @DisplayName("SA-08: clients of other groups may connect from any origin")
    void acceptsForeignOrigin() throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.setOrigin("https://other-group.example");

        try (WebSocketTestClient client = WebSocketTestClient.connect(port, headers)) {
            assertThat(client.nextMessage().path("type").asString()).isEqualTo("SERVER_INFO");
        }
    }

    private WebSocketTestClient connectAndReadServerInfo() throws Exception {
        WebSocketTestClient client = WebSocketTestClient.connect(port);
        assertThat(client.nextMessage().path("type").asString()).isEqualTo("SERVER_INFO");
        return client;
    }

    private Socket openRawWebSocket() throws Exception {
        Socket socket = new Socket("localhost", port);
        String handshake = String.join("\r\n",
                "GET /game HTTP/1.1",
                "Host: localhost:" + port,
                "Upgrade: websocket",
                "Connection: Upgrade",
                "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==",
                "Sec-WebSocket-Version: 13",
                "", "");
        socket.getOutputStream().write(handshake.getBytes(StandardCharsets.US_ASCII));
        socket.getOutputStream().flush();
        return socket;
    }

    private static void assertStillServed(WebSocketTestClient client) throws Exception {
        client.send(ClientMessages.passMove());
        assertError(client.nextMessage(), "PLAYER_NOT_CONNECTED", "PASS_MOVE");
    }

    private static void assertError(JsonNode message, String expectedCode, String expectedType) {
        assertThat(errorCode(message)).isEqualTo(expectedCode);
        assertThat(message.path("data").path("correlationType").asString()).isEqualTo(expectedType);
    }

    private static String errorCode(JsonNode message) {
        assertThat(message.path("type").asString()).isEqualTo("ERROR");
        return message.path("data").path("errorCode").asString();
    }
}
