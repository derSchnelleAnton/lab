package edu.mci.labgroup3.player_client.service;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.ServerMessages;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlayerClientWebsocketServiceTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final Duration SHORT_ACK_TIMEOUT = Duration.ofMillis(50);
    private static final Duration LONG_ACK_TIMEOUT = Duration.ofSeconds(10);
    private static final GetActiveServersResponse SERVER = new GetActiveServersResponse(
            "srv-1", "MCI Arena #1", "192.168.1.100", 9000L, 4, 1, GameState.LOBBY);

    @Mock
    private HttpClient httpClient;
    @Mock
    private WebSocket.Builder builder;
    @Mock
    private WebSocket webSocket;

    private final List<URI> requestedUris = new ArrayList<>();
    private final List<WebSocket.Listener> socketListeners = new ArrayList<>();
    private final RecordingListener recorder = new RecordingListener();

    private PlayerClientWebsocketService service;

    @BeforeEach
    void setUp() {
        when(httpClient.newWebSocketBuilder()).thenReturn(builder);
        when(builder.connectTimeout(any(Duration.class))).thenReturn(builder);
        when(builder.buildAsync(any(URI.class), any(WebSocket.Listener.class))).thenAnswer(invocation -> {
            requestedUris.add(invocation.getArgument(0));
            socketListeners.add(invocation.getArgument(1));
            return CompletableFuture.completedFuture(webSocket);
        });
        service = new PlayerClientWebsocketService(MAPPER, httpClient, LONG_ACK_TIMEOUT);
    }

    // ---------- Handshake and CONNECT (FA-06, SCH-C-01) ----------

    @Test
    @DisplayName("FA-06: connects to ws://host:port/game of the selected server")
    void connect_usesHostAndPortOfSelectedServer() {
        service.connect(SERVER, "Alice", recorder);

        assertThat(requestedUris).containsExactly(URI.create("ws://192.168.1.100:9000/game"));
    }

    @Test
    @DisplayName("SCH-C-01: does not send CONNECT before SERVER_INFO has arrived")
    void onOpen_doesNotSendConnectBeforeServerInfo() {
        service.connect(SERVER, "Alice", recorder);

        openLatestSocket(webSocket);

        verify(webSocket, never()).sendText(any(), eq(true));
    }

    @Test
    @DisplayName("SCH-C-01: sends CONNECT with the username after SERVER_INFO")
    void serverInfo_triggersConnectWithUsername() throws Exception {
        service.connect(SERVER, "Alice", recorder);

        openSocketAndReceiveServerInfo();

        ArgumentCaptor<CharSequence> sentText = ArgumentCaptor.forClass(CharSequence.class);
        verify(webSocket).sendText(sentText.capture(), eq(true));
        assertThat(MAPPER.readTree(sentText.getValue().toString()))
                .isEqualTo(MAPPER.readTree("{\"type\":\"CONNECT\",\"data\":{\"username\":\"Alice\"}}"));
    }

    @Test
    @DisplayName("SCH-C-01: sends CONNECT only once, even if SERVER_INFO arrives twice")
    void secondServerInfo_doesNotSendConnectAgain() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        deliver(ServerMessages.serverInfo());

        verify(webSocket, times(1)).sendText(any(), eq(true));
    }

    // ---------- CONNECT_ACK (FA-06, SA-02) ----------

    @Test
    @DisplayName("SA-02: hands CONNECT_ACK with the identifier token to the listener")
    void connectAck_isDeliveredWithIdentifierToken() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        deliver(ServerMessages.connectAck("p-101", "Alice"));

        assertThat(recorder.errors).isEmpty();
        assertThat(recorder.acks).hasSize(1);
        assertThat(recorder.acks.getFirst().getPlayerId()).isEqualTo("p-101");
        assertThat(recorder.acks.getFirst().getUsername()).isEqualTo("Alice");
        assertThat(recorder.acks.getFirst().getIdentifierToken()).isEqualTo("token-123");
    }

    @Test
    @DisplayName("FA-06: assembles a CONNECT_ACK that arrives in several fragments")
    void connectAck_inFragments_isDeliveredOnce() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();
        String json = ServerMessages.connectAck();
        int middle = json.length() / 2;

        latestSocketListener().onText(webSocket, json.substring(0, middle), false);
        latestSocketListener().onText(webSocket, json.substring(middle), true);

        assertThat(recorder.errors).isEmpty();
        assertThat(recorder.acks).hasSize(1);
    }

    @Test
    @DisplayName("KA-02: ignores message types the login does not handle")
    void unhandledMessage_isIgnored() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        deliver(ServerMessages.lobbyState());
        deliver(ServerMessages.connectAck());

        assertThat(recorder.errors).isEmpty();
        assertThat(recorder.acks).hasSize(1);
    }

    // ---------- Server errors (asyncapi.yaml: x-error-codes of CONNECT) ----------

    @ParameterizedTest(name = "{0}")
    @CsvSource({"LOBBY_FULL", "USERNAME_TAKEN", "GAME_ALREADY_STARTED"})
    @DisplayName("FA-06: reports the errorCode of an ERROR message to the listener")
    void error_reportsErrorCode(String errorCode) {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        deliver(ServerMessages.gameError(ErrorCode.valueOf(errorCode), "CONNECT"));

        assertThat(recorder.errors).containsExactly(errorCode);
        assertThat(recorder.acks).isEmpty();
    }

    // ---------- Invalid input (KA-02, RA-04) ----------

    static Stream<String> invalidMessages() {
        return Stream.of(
                ServerMessages.raw("this is not json"),
                ServerMessages.raw("{\"type\":\"ERROR\",\"data\":{\"errorCode\":\"NOT_A_CODE\","
                        + "\"correlationType\":\"CONNECT\"}}"));
    }

    @ParameterizedTest
    @MethodSource("invalidMessages")
    @DisplayName("KA-02: reports INVALID_MESSAGE for a message that violates the protocol")
    void invalidMessage_reportsInvalidMessage(String json) {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        deliver(json);

        assertThat(recorder.errors).containsExactly("INVALID_MESSAGE");
    }

    // ---------- Connection problems (FA-06) ----------

    @Test
    @DisplayName("FA-06: reports CONNECTION_FAILED when the connection cannot be established")
    void connect_whenBuildFails_reportsConnectionFailed() {
        when(builder.buildAsync(any(URI.class), any(WebSocket.Listener.class)))
                .thenReturn(CompletableFuture.failedFuture(new IOException("refused")));

        service.connect(SERVER, "Alice", recorder);

        assertThat(recorder.errors).containsExactly("CONNECTION_FAILED");
    }

    @Test
    @DisplayName("FA-06: reports CONNECTION_FAILED when the socket signals an error")
    void onError_reportsConnectionFailed() {
        service.connect(SERVER, "Alice", recorder);
        openLatestSocket(webSocket);

        latestSocketListener().onError(webSocket, new IOException("reset"));

        assertThat(recorder.errors).containsExactly("CONNECTION_FAILED");
    }

    @Test
    @DisplayName("FA-06: reports CONNECTION_CLOSED when the server closes before CONNECT_ACK")
    void onClose_beforeAck_reportsConnectionClosed() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        latestSocketListener().onClose(webSocket, WebSocket.NORMAL_CLOSURE, "bye");

        assertThat(recorder.errors).containsExactly("CONNECTION_CLOSED");
    }

    @Test
    @DisplayName("FA-06: reports CONNECT_TIMEOUT when SERVER_INFO never arrives")
    void noServerInfo_reportsConnectTimeout() throws Exception {
        service = new PlayerClientWebsocketService(MAPPER, httpClient, SHORT_ACK_TIMEOUT);
        service.connect(SERVER, "Alice", recorder);
        openLatestSocket(webSocket);

        String code = recorder.firstError.get(2, TimeUnit.SECONDS);

        assertThat(code).isEqualTo("CONNECT_TIMEOUT");
    }

    @Test
    @DisplayName("FA-06: reports CONNECT_TIMEOUT when CONNECT_ACK does not arrive in time")
    void noAck_reportsConnectTimeout() throws Exception {
        service = new PlayerClientWebsocketService(MAPPER, httpClient, SHORT_ACK_TIMEOUT);
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();

        String code = recorder.firstError.get(2, TimeUnit.SECONDS);

        assertThat(code).isEqualTo("CONNECT_TIMEOUT");
    }

    @Test
    @DisplayName("FA-06: reports exactly one outcome per attempt")
    void afterAck_laterEventsAreNotReported() {
        service.connect(SERVER, "Alice", recorder);
        openSocketAndReceiveServerInfo();
        deliver(ServerMessages.connectAck());

        latestSocketListener().onClose(webSocket, WebSocket.NORMAL_CLOSURE, "bye");
        latestSocketListener().onError(webSocket, new IOException("late"));

        assertThat(recorder.errors).isEmpty();
        assertThat(recorder.acks).hasSize(1);
    }

    // ---------- New attempt cancels the old one (FA-06) ----------

    @Test
    @DisplayName("FA-06: a new attempt closes the socket of the previous attempt")
    void connect_again_closesPreviousSocket() {
        WebSocket firstSocket = mock(WebSocket.class);
        service.connect(SERVER, "Alice", recorder);
        socketListeners.getFirst().onOpen(firstSocket);

        service.connect(SERVER, "Bob", new RecordingListener());

        verify(firstSocket).sendClose(eq(WebSocket.NORMAL_CLOSURE), anyString());
    }

    @Test
    @DisplayName("FA-06: a cancelled attempt reports nothing to its listener")
    void connect_again_cancelledAttemptStaysSilent() {
        WebSocket firstSocket = mock(WebSocket.class);
        service.connect(SERVER, "Alice", recorder);
        WebSocket.Listener firstListener = socketListeners.getFirst();
        firstListener.onOpen(firstSocket);
        service.connect(SERVER, "Bob", new RecordingListener());

        firstListener.onClose(firstSocket, WebSocket.NORMAL_CLOSURE, "closed by client");

        assertThat(recorder.errors).isEmpty();
        assertThat(recorder.acks).isEmpty();
    }

    @Test
    @DisplayName("FA-06: a cancelled attempt does not send CONNECT when SERVER_INFO arrives late")
    void connect_again_cancelledAttemptDoesNotSendConnect() {
        WebSocket firstSocket = mock(WebSocket.class);
        service.connect(SERVER, "Alice", recorder);
        WebSocket.Listener firstListener = socketListeners.getFirst();
        firstListener.onOpen(firstSocket);
        service.connect(SERVER, "Bob", new RecordingListener());

        firstListener.onText(firstSocket, ServerMessages.serverInfo(), true);

        verify(firstSocket, never()).sendText(any(), eq(true));
    }

    @Test
    @DisplayName("FA-06: a socket that opens after cancellation is closed without sending CONNECT")
    void lateOpen_afterCancel_closesSocketWithoutConnect() {
        WebSocket lateSocket = mock(WebSocket.class);
        service.connect(SERVER, "Alice", recorder);
        WebSocket.Listener firstListener = socketListeners.getFirst();
        service.connect(SERVER, "Bob", new RecordingListener());

        firstListener.onOpen(lateSocket);

        verify(lateSocket).sendClose(eq(WebSocket.NORMAL_CLOSURE), anyString());
        verify(lateSocket, never()).sendText(any(), eq(true));
    }

    // ---------- helpers ----------

    private WebSocket.Listener latestSocketListener() {
        return socketListeners.getLast();
    }

    private void openLatestSocket(WebSocket socket) {
        latestSocketListener().onOpen(socket);
    }

    private void openSocketAndReceiveServerInfo() {
        openLatestSocket(webSocket);
        deliver(ServerMessages.serverInfo());
    }

    private void deliver(String json) {
        latestSocketListener().onText(webSocket, json, true);
    }

    private static final class RecordingListener implements PlayerClientWebsocketService.ConnectionListener {
        private final List<ConnectAck.ConnectAckData> acks = new CopyOnWriteArrayList<>();
        private final List<String> errors = new CopyOnWriteArrayList<>();
        private final CompletableFuture<String> firstError = new CompletableFuture<>();

        @Override
        public void onConnectAck(ConnectAck.ConnectAckData playerData) {
            acks.add(playerData);
        }

        @Override
        public void onError(String code) {
            errors.add(code);
            firstError.complete(code);
        }
    }
}