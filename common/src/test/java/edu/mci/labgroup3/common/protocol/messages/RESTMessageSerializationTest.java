package edu.mci.labgroup3.common.protocol.messages;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.DelistServerRequest;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServers;
import edu.mci.labgroup3.common.protocol.messages.rest.Heartbeat;
import edu.mci.labgroup3.common.protocol.messages.rest.RegisterServerRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class RESTMessageSerializationTest {

    /**
     * We use an instance of Jackson's ObjectMapper to serialize and deserialize messages.
     * Also, we are very strict by enabling the two deserialization features. They
     * make it much harder to ignore errors in data.
     * FAIL_ON_MISSING_CREATOR_PROPERTIES should be turned off in the actual code
     * because it is against Postel's law in our case -> we should accept a lot from
     * others but be careful in what we do.
     */
    private final ObjectMapper objectMapper = JsonMapper.builder()
        .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
        .build();

    private record MessageCase(String displayName, String json, RESTSendable message) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    // Here we prepare our test data for tests that should pass
    private static Stream<MessageCase> passingMessageCases() {
        return
            Stream.of(
                new MessageCase(
                    "PassingRegisterServerRequest",
                    """
                    {"name":"Gameserver Group 3","host":"192.168.1.100","port":9000,"maxPlayers":4}
                    """,
                    new RegisterServerRequest("Gameserver Group 3", "192.168.1.100", 9000, 4)
                ),
                new MessageCase(
                    "PassingHeartbeat",
                    """
                    {"status":"RUNNING","currentPlayers":2,"maxPlayers":4}
                    """,
                    new Heartbeat(GameState.RUNNING, 2, 4)
                ),
                new MessageCase(
                    "PassingDelistServerRequest",
                    """
                    {}
                    """,
                    new DelistServerRequest()
                ),
                new MessageCase(
                    "PassingGetActiveServers",
                    """
                    {}
                    """,
                    new GetActiveServers()
                )
            );
    }

    // Here we prepare our test data for tests that should pass
    private static Stream<MessageCase> failingMessageCases() {
        return
            Stream.of(
                new MessageCase(
                    "FailingRegisterServerRequest",
                    """
                    {"name":"Gameserver Group 3","port":9000,"maxPlayers":4}
                    """,
                    new RegisterServerRequest("Gameserver Group 3", "192.168.1.100", 9000, 4)
                ),
                new MessageCase(
                    "FailingHeartbeat",
                    """
                    {"status":"RUNNING","maxPlayers":4}
                    """,
                    new Heartbeat(GameState.RUNNING, 2, 4)
                ),
                new MessageCase(
                    "FailingDelistServerRequest",
                    """
                    {"status":"failsBecauseStatusDoesNotExist"}
                    """,
                    new DelistServerRequest()
                ),
                new MessageCase(
                    "FailingGetActiveServers",
                    """
                    {"status":"failsBecauseStatusDoesNotExist"}
                    """,
                    new GetActiveServers()
                )
            );
    }

    /**
     * ParameterizedTest:
     *      The test can take MessageCase as input parameter
     * MethodSource("messageCases"):
     *      The ParameterizedTest now knows which member to put into the test.
     *      We can specify several Streams of MessageCase and use this to tell the test which one to pick.
     * (name = {0}):
     *      Tells the test case to use the first member in the MessageCase record as test name.
     *      So primarily something like 'RegisterServerRequest' should appear as test name and
     *      'serializesToExpectedJson' should appear only secondary.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("passingMessageCases")
    public void serializesToExpectedJson(MessageCase testCase) {
        String serializedMessage = assertDoesNotThrow(() -> objectMapper.writeValueAsString(testCase.message()));

        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(serializedMessage));

        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));

        assertEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passingMessageCases")
    public void deserializesFromJson(MessageCase testCase) {
        RESTSendable deserialized = assertDoesNotThrow(() ->
            objectMapper.readValue(testCase.json(), testCase.message().getClass()));
        assertInstanceOf(testCase.message().getClass(), deserialized);

        String reserialized = assertDoesNotThrow(() -> objectMapper.writeValueAsString(deserialized));
        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(reserialized));
        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));
        assertEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("failingMessageCases")
    public void doesNotSerializeToExpectedJson(MessageCase testCase) {
        String serializedMessage = assertDoesNotThrow(() -> objectMapper.writeValueAsString(testCase.message()));

        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(serializedMessage));

        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));

        assertNotEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("failingMessageCases")
    public void doesNotSerializeFromJson(MessageCase testCase) {
        assertThrows(JacksonException.class, () -> objectMapper.readValue(testCase.json(), testCase.message().getClass()));
    }

}
