package edu.mci.labgroup3.common.protocol.messages;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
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

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * See class ServerMessages for info (works the same way)
 */
public final class ClientMessages {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private ClientMessages() {
    }

    public static String connect() {
        return connect("Alice");
    }

    public static String connect(String userName) {
        return asJson(new Connect(new Connect.ConnectData(userName)));
    }

    public static String disconnect() {
        return asJson(new Disconnect(new EmptyData()));
    }

    public static String moveFigure() {
        return moveFigure(1, 2);
    }

    public static String moveFigure(int row, int column) {
        return asJson(new MoveFigure(new MoveFigure.MoveFigureData(new Coordinates(row, column))));
    }

    public static String passMove() {
        return asJson(new PassMove(new EmptyData()));
    }

    public static String pushTile() {
        return pushTile(1, 0, Rotation.ROTATION_90, Direction.RIGHT);
    }

    public static String pushTile(int rowIndex, int columnIndex, Rotation rotation, Direction direction) {
        return asJson(new PushTile(
            new PushTile.PushTileData(rowIndex, columnIndex, rotation, direction)));
    }

    public static String rematchRequest() {
        return rematchRequest(true);
    }

    public static String rematchRequest(boolean ready) {
        return asJson(new RematchRequest(new RematchRequest.RematchRequestData(ready)));
    }

    public static String setAiMode() {
        return setAiMode(true);
    }

    public static String setAiMode(boolean enabled) {
        return asJson(new SetAIMode(new SetAIMode.SetAIModeData(enabled)));
    }

    public static String startGame() {
        return asJson(new StartGame(new EmptyData()));
    }

    public static String updateLobbySettings() {
        return updateLobbySettings(TestFixtures.settings());
    }

    public static String updateLobbySettings(GameSettings settings) {
        return asJson(new UpdateLobbySettings(
            new UpdateLobbySettings.UpdateLobbySettingsData(settings)));
    }

    public static String useBonus() {
        return useBonus(BonusType.BEAM, 0, 0);
    }

    public static String useBonus(BonusType bonusType, int row, int column) {
        return asJson(new UseBonus(new UseBonus.UseBonusData(
            bonusType, new UseBonus.UseBonusData.Params(new Coordinates(row, column)))));
    }

    // internal helper
    private static String asJson(Sendable message) {
        try {
            return MAPPER.writeValueAsString(message);
        } catch (JacksonException e) {
            throw new IllegalStateException("Test message is not serializable", e);
        }
    }

    public static String raw(String json) {
        return json;
    }
}
