package edu.mci.labgroup3.common.protocol.messages;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.ws_client.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class WSClientMessageSerializationTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .build();

    private record MessageCase(String displayName, String json, WSClientSendable message) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    private record InvalidMessageCase(String displayName, String json) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    // Here we prepare test data for tests that should pass
    private static Stream<MessageCase> passingMessageCases() {
        return Stream.of(
                new MessageCase(
                        "Connect",
                        """
                                {"type":"CONNECT","data":{"username":"Alice"}}
                                """,
                        new Connect(new Connect.ConnectData("Alice"))
                ),
                new MessageCase(
                        "Disconnect",
                        """
                                {"type":"DISCONNECT","data":{}}
                                """,
                        new Disconnect(new EmptyData())
                ),
                new MessageCase(
                        "MoveFigure",
                        """
                                {"type":"MOVE_FIGURE","data":{"targetCoordinates":{"row":1,"column":2}}}
                                """,
                        new MoveFigure(new MoveFigure.MoveFigureData(new Coordinates(1, 2)))
                ),
                new MessageCase(
                        "PassMove",
                        """
                                {"type":"PASS_MOVE","data":{}}
                                """,
                        new PassMove(new EmptyData())
                ),
                new MessageCase(
                        "PushTile",
                        """
                                {"type":"PUSH_TILE","data":{"rowIndex":1,"columnIndex":2,"rotation":1,"direction":"RIGHT"}}
                                """,
                        new PushTile(new PushTile.PushTileData(1, 2, Rotation.ROTATION_90, Direction.RIGHT))
                ),
                new MessageCase(
                        "RematchRequest",
                        """
                                {"type":"REMATCH_REQUEST","data":{"ready":true}}
                                """,
                        new RematchRequest(new RematchRequest.RematchRequestData(true))
                ),
                new MessageCase(
                        "SetAIMode",
                        """
                                {"type":"SET_AI_MODE","data":{"enabled":true}}
                                """,
                        new SetAIMode(new SetAIMode.SetAIModeData(true))
                ),
                new MessageCase(
                        "StartGame",
                        """
                                {"type":"START_GAME","data":{}}
                                """,
                        new StartGame(new EmptyData())
                ),
                new MessageCase(
                        "UpdateLobbySettings",
                        """
                                {"type":"UPDATE_LOBBY_SETTINGS","data":{"settings":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSeconds":60,"bonusSpawnInterval":120}}}
                                """,
                        new UpdateLobbySettings(new UpdateLobbySettings.UpdateLobbySettingsData(
                                new GameSettings(new GameSettings.BoardSize(7, 7), 4, 6, 1800, 60, 120)))
                ),
                new MessageCase(
                        "UseBonus",
                        """
                                {"type":"USE_BONUS","data":{"bonusType":"BEAM","params":{"targetCoordinates":{"row":0,"column":0}}}}
                                """,
                        new UseBonus(new UseBonus.UseBonusData(
                                BonusType.BEAM,
                                new UseBonus.UseBonusData.Params(new Coordinates(0, 0))))
                )
        );
    }

    // Here we prepare test data for tests that must fail during deserialization
    private static Stream<InvalidMessageCase> failingMessageCases() {
        return Stream.of(
                new InvalidMessageCase(
                        "ConnectWithoutUserName",
                        """
                                {"type":"CONNECT","data":{}}
                                """
                ),
                new InvalidMessageCase(
                        "ConnectWithMisspelledType",
                        """
                                {"type":"CONNCT","data":{"username":"Alice"}}
                                """
                ),
                new InvalidMessageCase(
                        "MoveFigureWithoutData",
                        """
                                {"type":"MOVE_FIGURE"}
                                """
                ),
                new InvalidMessageCase(
                        "PushTileWithTypoInDirection",
                        """
                                {"type":"PUSH_TILE","data":{"rowIndex":1,"columnIndex":2,"rotation":1,"direction":"RGIHT"}}
                                """
                ),
                new InvalidMessageCase(
                        "PushTileWithUnknownRotation",
                        """
                                {"type":"PUSH_TILE","data":{"rowIndex":1,"columnIndex":2,"rotation":7,"direction":"RIGHT"}}
                                """
                ),
                new InvalidMessageCase(
                        "PushTileWithUnknownProperty",
                        """
                                {"type":"PUSH_TILE","data":{"rowIndex":1,"columnIndex":2,"rotation":1,"direction":"RIGHT","suprise":true}}
                                """
                ),
                new InvalidMessageCase(
                        "UseBonusWithTypoInBonusType",
                        """
                                {"type":"USE_BONUS","data":{"bonusType":"BEMA","params":{"targetCoordinates":{"row":0,"column":0}}}}
                                """
                ),
                new InvalidMessageCase(
                        "StartGameWithLowercaseType",
                        """
                                {"type":"start_game","data":{}}
                                """
                ),
                new InvalidMessageCase(
                        "UpdateLobbySettingsWithoutSettings",
                        """
                                {"type":"UPDATE_LOBBY_SETTINGS","data":{}}
                                """
                ),
                new InvalidMessageCase(
                        "UpdateLobbySettingsWithUnknownProperty",
                        """
                                {"type":"UPDATE_LOBBY_SETTINGS","data":{"settings":{"boardSize":{"rows":7,"cols":7},"maxPlayers":4,"treasureCardCount":6,"gameDurationInSeconds":1800,"turnTimeoutInSecond":60,"bonusSpawnInterval":120}}}
                                """
                )
        );
    }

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
        // Through the interface, so the type registry resolves the concrete class.
        WSClientSendable deserialized = assertDoesNotThrow(() ->
                objectMapper.readValue(testCase.json(), WSClientSendable.class));
        assertInstanceOf(testCase.message().getClass(), deserialized);

        // Reserializing the deserialized message must reproduce the original JSON.
        String reserialized = assertDoesNotThrow(() -> objectMapper.writeValueAsString(deserialized));
        JsonNode actual = assertDoesNotThrow(() -> objectMapper.readTree(reserialized));
        JsonNode expected = assertDoesNotThrow(() -> objectMapper.readTree(testCase.json()));
        assertEquals(expected, actual);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("failingMessageCases")
    public void rejectsInvalidJson(InvalidMessageCase testCase) {
        assertThrows(JacksonException.class,
                () -> objectMapper.readValue(testCase.json(), WSClientSendable.class));
    }
}
