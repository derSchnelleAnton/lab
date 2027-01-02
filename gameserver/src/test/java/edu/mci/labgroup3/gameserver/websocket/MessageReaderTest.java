package edu.mci.labgroup3.gameserver.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.protocol.messages.ClientMessages;
import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Connect;
import edu.mci.labgroup3.common.protocol.messages.ws_client.Disconnect;
import edu.mci.labgroup3.common.protocol.messages.ws_client.MoveFigure;
import edu.mci.labgroup3.common.protocol.messages.ws_client.PassMove;
import edu.mci.labgroup3.common.protocol.messages.ws_client.PushTile;
import edu.mci.labgroup3.common.protocol.messages.ws_client.RematchRequest;
import edu.mci.labgroup3.common.protocol.messages.ws_client.SetAIMode;
import edu.mci.labgroup3.common.protocol.messages.ws_client.StartGame;
import edu.mci.labgroup3.common.protocol.messages.ws_client.UpdateLobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_client.UseBonus;

class MessageReaderTest {

    private static final String PUSH_TILE = "{\"type\":\"PUSH_TILE\",\"data\":{\"rowIndex\":%s,\"columnIndex\":0,"
            + "\"rotation\":%s,\"direction\":%s}}";

    private final MessageReader reader = new MessageReader(JsonMapper.builder().build());

    static Stream<Arguments> clientMessages() {
        return Stream.of(
                arguments(ClientMessages.connect(), Connect.class),
                arguments(ClientMessages.disconnect(), Disconnect.class),
                arguments(ClientMessages.moveFigure(), MoveFigure.class),
                arguments(ClientMessages.passMove(), PassMove.class),
                arguments(ClientMessages.pushTile(), PushTile.class),
                arguments(ClientMessages.rematchRequest(), RematchRequest.class),
                arguments(ClientMessages.setAiMode(), SetAIMode.class),
                arguments(ClientMessages.startGame(), StartGame.class),
                arguments(ClientMessages.updateLobbySettings(), UpdateLobbySettings.class),
                arguments(ClientMessages.useBonus(), UseBonus.class));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("clientMessages")
    @DisplayName("SA-08: every client message of the contract is read as its message class")
    void readsEveryClientMessage(String json, Class<? extends WSClientSendable> expectedClass) {
        WSClientSendable message = reader.read(json);

        assertThat(message).isExactlyInstanceOf(expectedClass);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
        "", "   ", "null", "[]", "\"CONNECT\"", "{bad", "{}",
        "{\"type\":\"CONNECT\",\"data\":{\"username\":\"Alice\"}} trailing",
        "{\"data\":{}}",
        "{\"type\":null,\"data\":{}}",
        "{\"type\":5,\"data\":{}}"
    })
    @DisplayName("RA-04: a message without a readable type is rejected with INVALID_COMMAND")
    void rejectsUnreadableMessage(String json) {
        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
    }

    static Stream<Arguments> invalidMessagesWithReadableType() {
        return Stream.of(
                arguments("{\"type\":\"FLY\",\"data\":{}}", "FLY"),
                arguments("{\"type\":\"CONNECT\"}", "CONNECT"),
                arguments("{\"type\":\"CONNECT\",\"data\":null}", "CONNECT"),
                arguments("{\"type\":\"CONNECT\",\"data\":{}}", "CONNECT"),
                arguments("{\"type\":\"CONNECT\",\"data\":{\"username\":null}}", "CONNECT"),
                arguments("{\"type\":\"PUSH_TILE\",\"data\":\"left\"}", "PUSH_TILE"),
                arguments("{\"type\":\"START_GAME\"}", "START_GAME"));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidMessagesWithReadableType")
    @DisplayName("RA-04: an invalid message with a readable type is rejected and keeps its type for the answer")
    void rejectsInvalidMessageAndKeepsType(String json, String expectedType) {
        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
        assertThat(exception.getMessageType()).contains(expectedType);
    }

    @Test
    @DisplayName("SA-08: additional fields from other groups' clients are ignored")
    void ignoresAdditionalFields() {
        String json = "{\"type\":\"CONNECT\",\"extra\":1,\"data\":{\"username\":\"Alice\",\"extra\":true}}";

        WSClientSendable message = reader.read(json);

        assertThat(message).isInstanceOfSatisfying(Connect.class,
                connect -> assertThat(connect.getData().getUsername()).isEqualTo("Alice"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISCONNECT", "PASS_MOVE", "START_GAME"})
    @DisplayName("KA-02: fields in data are rejected where the contract requires empty data")
    void rejectsFieldsInEmptyData(String type) {
        String json = "{\"type\":\"" + type + "\",\"data\":{\"rows\":7}}";

        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
    }

    @Test
    @DisplayName("SA-08: a push with the types of the contract is accepted")
    void acceptsPushWithCorrectTypes() {
        WSClientSendable message = reader.read(PUSH_TILE.formatted("1", "1", "\"RIGHT\""));

        assertThat(message).isInstanceOfSatisfying(PushTile.class,
                push -> assertThat(push.getData().getRowIndex()).isEqualTo(1));
    }

    static Stream<Arguments> messagesWithWrongTypes() {
        return Stream.of(
                arguments("row as text", PUSH_TILE.formatted("\"1\"", "1", "\"RIGHT\"")),
                arguments("row as decimal", PUSH_TILE.formatted("1.9", "1", "\"RIGHT\"")),
                arguments("row out of integer range", PUSH_TILE.formatted("99999999999", "1", "\"RIGHT\"")),
                arguments("unknown rotation", PUSH_TILE.formatted("1", "4", "\"RIGHT\"")),
                arguments("direction as number", PUSH_TILE.formatted("1", "1", "0")),
                arguments("unknown direction", PUSH_TILE.formatted("1", "1", "\"SIDEWAYS\"")),
                arguments("username as number", "{\"type\":\"CONNECT\",\"data\":{\"username\":5}}"),
                arguments("username as boolean", "{\"type\":\"CONNECT\",\"data\":{\"username\":true}}"),
                arguments("enabled as number", "{\"type\":\"SET_AI_MODE\",\"data\":{\"enabled\":1}}"),
                arguments("enabled as text", "{\"type\":\"SET_AI_MODE\",\"data\":{\"enabled\":\"true\"}}"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("messagesWithWrongTypes")
    @DisplayName("RA-04: a value whose JSON type or range breaks the contract is rejected, not converted")
    void rejectsWrongJsonTypes(String description, String json) {
        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMAND);
    }

    static Stream<String> messagesWithHalfCharacters() {
        // An unpaired surrogate is valid JSON, but it cannot be written to a WebSocket as UTF-8.
        String halfCharacter = "\\" + "ud800";
        return Stream.of(
                "{\"type\":\"" + halfCharacter + "\",\"data\":{}}",
                "{\"type\":\"CONNECT\",\"data\":{\"username\":\"Al" + halfCharacter + "ice\"}}");
    }

    @ParameterizedTest(name = "[{index}]")
    @MethodSource("messagesWithHalfCharacters")
    @DisplayName("SA-01: text that cannot be sent back to the clients is rejected")
    void rejectsTextThatCannotBeSent(String json) {
        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
        assertThat(exception.getMessageType().orElse("").chars()).noneMatch(unit -> unit == 0xD800);
    }

    @Test
    @DisplayName("SA-01: a deeply nested message is rejected without an unexpected error")
    void rejectsDeepNesting() {
        int depth = 3000;
        String json = "{\"type\":\"CONNECT\",\"data\":" + "[".repeat(depth) + "]".repeat(depth) + "}";

        InvalidMessageException exception =
                catchThrowableOfType(InvalidMessageException.class, () -> reader.read(json));

        assertThat(exception).isNotNull();
    }
}
