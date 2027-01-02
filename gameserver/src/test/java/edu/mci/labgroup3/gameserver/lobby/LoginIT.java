package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;

import edu.mci.labgroup3.common.protocol.messages.ClientMessages;
import edu.mci.labgroup3.gameserver.test_support.WebSocketTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "gameserver.login-window=3s",
    "logging.level.edu.mci.labgroup3=DEBUG"
})
// No message frees a seat before SCRUM-72, so every test needs a new lobby.
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@ExtendWith(OutputCaptureExtension.class)
class LoginIT {

    @LocalServerPort
    private int port;

    @Autowired
    private Lobby lobby;

    @Test
    @DisplayName("FA-01: CONNECT after SERVER_INFO is answered with a complete CONNECT_ACK")
    void logsIn() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            assertThat(client.nextMessage().path("type").asString()).isEqualTo("SERVER_INFO");

            client.send(ClientMessages.connect("Alice"));

            JsonNode ack = client.nextMessage();
            assertThat(ack.path("type").asString()).isEqualTo("CONNECT_ACK");
            assertThat(ack.path("data").path("username").asString()).isEqualTo("Alice");
            assertThat(ack.path("data").path("isAdmin").asBoolean()).isTrue();
            assertThat(ack.path("data").path("playerId").asString()).isNotBlank();
            assertThat(ack.path("data").path("playerColor").asString()).isIn("RED", "BLUE", "GREEN", "YELLOW");
            assertThat(ack.path("data").path("identifierToken").asString()).isNotBlank();
        }
    }

    @Test
    @DisplayName("SCH-C-01: a logged-in player stays connected after the login window")
    void staysConnectedAfterLoginWindow() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            logIn(client, "Alice");

            Thread.sleep(4000);

            assertThat(client.isOpen()).isTrue();
        }
    }

    @Test
    @DisplayName("SA-02: no other client ever receives the token of a player")
    void keepsTokenPrivate() throws Exception {
        try (WebSocketTestClient alice = WebSocketTestClient.connect(port);
                WebSocketTestClient bob = WebSocketTestClient.connect(port)) {
            String aliceToken = logIn(alice, "Alice");
            String bobToken = logIn(bob, "Bob");

            // The answer to an unreadable message marks that everything sent before has arrived.
            alice.send("{bad");
            alice.nextMessageOfType("ERROR");
            bob.send("{bad");
            bob.nextMessageOfType("ERROR");

            assertThat(alice.history()).noneMatch(message -> message.contains(bobToken));
            assertThat(bob.history()).noneMatch(message -> message.contains(aliceToken));
        }
    }

    @Test
    @DisplayName("SCH-S-17: a taken name is reported to its sender, who can try again with another name")
    void allowsRetryAfterTakenName() throws Exception {
        try (WebSocketTestClient alice = WebSocketTestClient.connect(port);
                WebSocketTestClient bob = WebSocketTestClient.connect(port)) {
            logIn(alice, "Alice");

            bob.send(ClientMessages.connect("Alice"));

            assertLoginError(bob, "USERNAME_TAKEN");
            assertThat(logIn(bob, "Bob")).isNotBlank();
            assertThat(alice.history()).noneMatch(message -> message.contains("USERNAME_TAKEN"));
        }
    }

    // TODO(SCRUM-63): the error code waits for the answer of the interface representative.
    @Test
    @DisplayName("SA-05: an invalid name is rejected and the next login works")
    void allowsRetryAfterInvalidName() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            client.send(ClientMessages.connect("<b>"));

            assertLoginError(client, "INVALID_COMMAND");
            assertThat(logIn(client, "Alice")).isNotBlank();
        }
    }

    @Test
    @DisplayName("SA-01: a CONNECT without a name is rejected and the next login works")
    void allowsRetryAfterMissingName() throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            client.send("{\"type\":\"CONNECT\",\"data\":{}}");

            assertLoginError(client, "INVALID_COMMAND");
            assertThat(logIn(client, "Alice")).isNotBlank();
        }
    }

    @Test
    @DisplayName("SA-07: the token never appears in the log")
    void neverLogsToken(CapturedOutput output) throws Exception {
        try (WebSocketTestClient client = WebSocketTestClient.connect(port)) {
            String token = logIn(client, "Alice");
            client.close();
            await().until(() -> !lobby.getMembers().getFirst().isConnected());

            assertThat(output.getAll()).contains("Alice").doesNotContain(token);
        }
    }

    @Test
    @DisplayName("SA-02: a player who loses the connection keeps the seat and the token for a reconnect")
    void keepsMemberAfterConnectionLoss() throws Exception {
        try (WebSocketTestClient alice = WebSocketTestClient.connect(port);
                WebSocketTestClient other = WebSocketTestClient.connect(port)) {
            String token = logIn(alice, "Alice");

            alice.close();

            await().until(() -> !lobby.getMembers().getFirst().isConnected());
            assertThat(lobby.getMembers().getFirst().getIdentifierToken()).isEqualTo(token);
            other.send(ClientMessages.connect("Alice"));
            assertLoginError(other, "USERNAME_TAKEN");
        }
    }

    private static String logIn(WebSocketTestClient client, String username) throws Exception {
        client.send(ClientMessages.connect(username));
        return client.nextMessageOfType("CONNECT_ACK").path("data").path("identifierToken").asString();
    }

    private static void assertLoginError(WebSocketTestClient client, String expectedCode) throws Exception {
        JsonNode error = client.nextMessageOfType("ERROR");
        assertThat(error.path("data").path("errorCode").asString()).isEqualTo(expectedCode);
        assertThat(error.path("data").path("correlationType").asString()).isEqualTo("CONNECT");
    }
}
