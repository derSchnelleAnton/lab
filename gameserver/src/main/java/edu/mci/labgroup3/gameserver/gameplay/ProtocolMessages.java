package edu.mci.labgroup3.gameserver.gameplay;

import java.time.ZoneOffset;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.domain.sprint1.Model;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Treasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusUsed;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameOver;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.common.protocol.messages.ws_server.NextTreasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TreasureFound;

/**
 * Converts internal messages to the message types of the common module and serializes them as defined
 * by version 4.0.0 of the WebSocket protocol.
 *
 * <p>The common types still carry the treasure names of version 3. The mapper leaves them out, so that
 * the common types and the player client can be migrated separately.
 */
public final class ProtocolMessages {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addMixIn(Treasure.class, WithoutName.class)
            .addMixIn(NextTreasure.NextTreasureData.class, WithoutName.class)
            .addMixIn(TreasureFound.TreasureFoundData.class, WithoutTreasureName.class)
            .addMixIn(GameStateUpdate.GameStateUpdateData.Board.class, OptionalLastPush.class)
            .addMixIn(BonusUsed.Details.class, FlatPush.class)
            .addMixIn(GameError.ErrorData.class, OptionalMessage.class)
            .build();

    private ProtocolMessages() {
    }

    /**
     * Returns the mapper for outgoing messages.
     *
     * @return the shared, immutable mapper
     */
    public static ObjectMapper mapper() {
        return MAPPER;
    }

    /**
     * Converts an internal message to its protocol type.
     *
     * @param envelope internal message
     * @return the message to serialize
     * @throws IllegalArgumentException if the message type is not sent by the gameplay package
     */
    public static WSServerSendable convert(Messages.Envelope envelope) {
        return switch (envelope.type()) {
            case GameStateUpdate.TYPE -> toGameStateUpdate((Messages.Snapshot) envelope.data());
            case BonusUsed.TYPE -> toBonusUsed((Messages.BonusEffect) envelope.data());
            case TreasureFound.TYPE -> toTreasureFound((Treasures.Found) envelope.data());
            case NextTreasure.TYPE -> toNextTreasure((Treasures.Next) envelope.data());
            case GameOver.TYPE -> toGameOver((Ending.Result) envelope.data());
            case GameError.TYPE -> toGameError((Messages.Error) envelope.data());
            default -> throw new IllegalArgumentException("Unsupported message type: " + envelope.type());
        };
    }

    private static GameStateUpdate toGameStateUpdate(Messages.Snapshot snapshot) {
        Messages.BoardState boardState = snapshot.board();
        List<List<Tile>> tiles = boardState.tiles().stream()
                .map(row -> row.stream().map(ProtocolMessages::toTile).toList())
                .toList();
        GameStateUpdate.GameStateUpdateData.Board board = new GameStateUpdate.GameStateUpdateData.Board(
                boardState.rows(), boardState.cols(), tiles, toTile(boardState.spareTile()));
        if (boardState.lastPush() != null) {
            board.setLastPush(toPush(boardState.lastPush()));
        }

        Messages.TurnInfo turnInfo = snapshot.currentTurnInfo();
        GameStateUpdate.GameStateUpdateData.CurrentTurnInfo currentTurnInfo =
                new GameStateUpdate.GameStateUpdateData.CurrentTurnInfo(
                        turnInfo.activePlayerId(), turnInfo.turnState(),
                        turnInfo.turnEndTime().atOffset(ZoneOffset.UTC),
                        turnInfo.reachablePositions().stream().map(ProtocolMessages::toCoordinates).toList(),
                        turnInfo.remainingPushes());
        currentTurnInfo.setActiveBonus(turnInfo.activeBonus());

        return new GameStateUpdate(new GameStateUpdate.GameStateUpdateData(
                board, snapshot.players().stream().map(ProtocolMessages::toPlayer).toList(), currentTurnInfo));
    }

    private static GameStateUpdate.GameStateUpdateData.Player toPlayer(Messages.PlayerState state) {
        GameStateUpdate.GameStateUpdateData.Player player = new GameStateUpdate.GameStateUpdateData.Player(
                state.playerId(), state.username(), state.playerColor(), toCoordinates(state.homePosition()),
                state.remainingTreasureCount(), state.availableBonuses(), state.isConnected(), state.hasLeft(),
                state.isAiControlled());
        if (state.currentPosition() != null) {
            player.setCurrentPosition(toCoordinates(state.currentPosition()));
        }
        return player;
    }

    private static BonusUsed toBonusUsed(Messages.BonusEffect effect) {
        BonusUsed.Details details = new BonusUsed.Details();
        switch (effect.bonusType()) {
            case BEAM -> details.setTargetCoordinates(toCoordinates((Model.Position) effect.details()));
            case SWAP -> details.setSwappedWithPlayerId((String) effect.details());
            case PUSH_FIXED -> details.setPush(toPush((Model.Push) effect.details()));
            case PUSH_TWICE -> details.setPushes(((List<?>) effect.details()).stream()
                    .map(push -> toPush((Model.Push) push))
                    .toList());
        }
        return new BonusUsed(new BonusUsed.BonusUsedData(effect.playerId(), effect.bonusType(), details));
    }

    private static TreasureFound toTreasureFound(Treasures.Found found) {
        return new TreasureFound(new TreasureFound.TreasureFoundData(
                found.playerId(), found.treasureId(), found.treasureName(), found.pointsAwarded()));
    }

    private static NextTreasure toNextTreasure(Treasures.Next next) {
        NextTreasure.NextTreasureData data = new NextTreasure.NextTreasureData(next.remainingTreasureCount());
        data.setTreasureId(next.treasureId());
        data.setName(next.name());
        return new NextTreasure(data);
    }

    private static GameOver toGameOver(Ending.Result result) {
        List<GameOver.GameOverData.Ranking> ranking = result.ranking().stream()
                .map(entry -> new GameOver.GameOverData.Ranking(
                        entry.rank(), entry.playerId(), entry.username(), entry.totalScore(),
                        new GameOver.GameOverData.Stats(entry.stepsTaken(), entry.tilesPushed(),
                                entry.treasuresCollected(), entry.blockedPaths(), entry.achievements()),
                        entry.isConnected(), entry.hasLeft(),
                        new GameOver.GameOverData.ScoreBreakdown(
                                entry.treasurePoints(), entry.achievementPoints())))
                .toList();
        return new GameOver(new GameOver.GameOverData(result.reason(), result.winnerPlayerId(), ranking));
    }

    private static GameError toGameError(Messages.Error error) {
        return new GameError(new GameError.ErrorData(
                ErrorCode.valueOf(error.errorCode()), error.message(), error.correlationType()));
    }

    private static Tile toTile(Model.Tile source) {
        Tile tile = new Tile(List.copyOf(source.entrances()), Rotation.fromQuarterTurns(source.rotation()),
                source.fixed());
        if (source.treasure() != null) {
            tile.setTreasure(new Treasure(source.treasure().id(), source.treasure().name()));
        }
        tile.setBonus(source.bonus());
        return tile;
    }

    private static Push toPush(Model.Push push) {
        return new Push(push.row(), push.col(), Rotation.fromQuarterTurns(push.rotation()), push.direction());
    }

    private static Coordinates toCoordinates(Model.Position position) {
        return new Coordinates(position.row(), position.col());
    }

    // Jackson mix-ins: they adapt the JSON of the common types to protocol version 4.0.0.

    @JsonIgnoreProperties("name")
    private abstract static class WithoutName {
    }

    @JsonIgnoreProperties("treasureName")
    private abstract static class WithoutTreasureName {
    }

    private abstract static class OptionalLastPush {
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private Push lastPush;
    }

    private abstract static class FlatPush {
        @JsonUnwrapped
        private Push push;
    }

    private abstract static class OptionalMessage {
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private String message;
    }
}
