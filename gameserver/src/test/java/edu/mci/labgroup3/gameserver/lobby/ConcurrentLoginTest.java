package edu.mci.labgroup3.gameserver.lobby;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.domain.GameConfig;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.gameserver.connection.ClientConnection;
import edu.mci.labgroup3.gameserver.connection.LoginWindow;
import edu.mci.labgroup3.gameserver.connection.StateLock;
import edu.mci.labgroup3.gameserver.test_support.RecordingWebSocketSession;
import edu.mci.labgroup3.gameserver.websocket.CommandDispatcher;
import edu.mci.labgroup3.gameserver.websocket.MessageSender;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ConcurrentLoginTest {

    private static final int REPETITIONS = 50;
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final Lobby lobby = new Lobby(
            new GameConfig(7, 7, 4, 6, 1800, 60, 3), new UsernameValidator(), new IdentifierTokenGenerator());
    private final MessageSender sender = new MessageSender(MAPPER);
    private final CommandDispatcher dispatcher = new CommandDispatcher(sender, new StateLock(),
            List.of(new LoginHandler(lobby, mock(LoginWindow.class), sender)));
    private final RecordingWebSocketSession firstRecorder = new RecordingWebSocketSession();
    private final RecordingWebSocketSession secondRecorder = new RecordingWebSocketSession();

    @RepeatedTest(REPETITIONS)
    @DisplayName("SA-05: of two simultaneous logins with the same name exactly one succeeds")
    void acceptsNameOnlyOnce() throws InterruptedException {
        loginAtTheSameTime("Alice", "Alice");

        assertThat(firstAnswers()).containsExactlyInAnyOrder("CONNECT_ACK", "USERNAME_TAKEN");
        assertThat(lobby.getMembers()).hasSize(1);
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("FA-37: of two simultaneous logins for the last seat exactly one succeeds")
    void givesLastSeatOnlyOnce() throws InterruptedException {
        Stream.of("Carol", "Dave", "Erin").forEach(lobby::join);

        loginAtTheSameTime("Alice", "Bob");

        assertThat(firstAnswers()).containsExactlyInAnyOrder("CONNECT_ACK", "LOBBY_FULL");
        assertThat(lobby.getMembers()).hasSize(4);
    }

    private void loginAtTheSameTime(String firstName, String secondName) throws InterruptedException {
        ClientConnection first = new ClientConnection(firstRecorder.create("first"));
        ClientConnection second = new ClientConnection(secondRecorder.create("second"));
        CountDownLatch start = new CountDownLatch(1);
        Thread firstLogin = loginAfter(start, first, firstName);
        Thread secondLogin = loginAfter(start, second, secondName);

        start.countDown();
        firstLogin.join();
        secondLogin.join();
    }

    private Thread loginAfter(CountDownLatch start, ClientConnection connection, String username) {
        return Thread.ofPlatform().start(() -> {
            try {
                start.await();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
            dispatcher.dispatch(connection, new Connect(new Connect.ConnectData(username)));
        });
    }

    private List<String> firstAnswers() {
        await().until(() -> !firstRecorder.outgoing().isEmpty() && !secondRecorder.outgoing().isEmpty());
        return Stream.of(firstRecorder, secondRecorder)
                .map(recorder -> MAPPER.readTree(recorder.outgoing().getFirst()))
                .map(json -> json.path("data").path("errorCode").asString(json.path("type").asString()))
                .toList();
    }
}
