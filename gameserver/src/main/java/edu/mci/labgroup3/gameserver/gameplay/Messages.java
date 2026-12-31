package edu.mci.labgroup3.gameserver.gameplay;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import edu.mci.labgroup3.common.domain.sprint1.Board;
import edu.mci.labgroup3.common.domain.sprint1.Model.Game;
import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.Tile;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusUsed;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;

/**
 * Sends the public game state, bonus effects and errors of one game.
 * Implements FA-09, FA-28 and SA-04: no message contains treasure cards or identifier tokens.
 */
@RequiredArgsConstructor
public final class Messages {

    private final Game game;
    private final Bus bus;

    /** Sends the full game state to all players. */
    public void broadcast() {
        bus.broadcast(createStateUpdate());
    }

    /**
     * Sends the full game state to a reconnected player only.
     *
     * @param playerId id of the reconnected player
     */
    public void reconnect(String playerId) {
        bus.send(playerId, createStateUpdate());
    }

    /**
     * Reports a rejected command to its sender only.
     *
     * @param playerId        id of the sender
     * @param code            protocol error code
     * @param correlationType type of the rejected command
     */
    public void error(String playerId, ErrorCode code, String correlationType) {
        error(playerId, code, "Command rejected: " + code, correlationType);
    }

    /**
     * Reports a rejected command with an explanation to its sender only.
     *
     * @param playerId        id of the sender
     * @param code            protocol error code
     * @param message         explanation for the player
     * @param correlationType type of the rejected command
     */
    public void error(String playerId, ErrorCode code, String message, String correlationType) {
        bus.send(playerId, new Envelope(GameError.TYPE, new Error(code.getCode(), message, correlationType)));
    }

    /**
     * Announces the completed effect of a bonus to all players.
     *
     * @param effect the completed effect
     */
    public void broadcastBonusUsed(BonusEffect effect) {
        bus.broadcast(new Envelope(BonusUsed.TYPE, effect));
    }

    /**
     * Captures the public game state.
     *
     * @return an immutable copy that does not change with the game
     */
    public Snapshot snapshot() {
        Board board = game.board;
        BoardState boardState = new BoardState(
                board.rows(), board.cols(), board.snapshot(), board.spare(), board.lastPush());
        List<PlayerState> players = game.players.values().stream().map(Messages::toPlayerState).toList();
        TurnInfo turnInfo = new TurnInfo(game.active, game.phase, game.deadline,
                findReachablePositions(), game.activeBonus, game.remainingPushes);
        return new Snapshot(boardState, players, turnInfo);
    }

    private Envelope createStateUpdate() {
        return new Envelope(GameStateUpdate.TYPE, snapshot());
    }

    private static PlayerState toPlayerState(Player player) {
        return new PlayerState(player.id, player.username, player.color, player.position, player.home,
                player.cards.size(), List.copyOf(player.bonuses), player.connected, player.left,
                player.aiControlled);
    }

    private List<Position> findReachablePositions() {
        Player player = game.player(game.active);
        boolean isMovementReplaced = game.activeBonus == BonusType.BEAM || game.activeBonus == BonusType.SWAP;
        if (game.phase != TurnState.WAITING_FOR_MOVE || isMovementReplaced || player.position == null) {
            return List.of();
        }
        return game.board.distances(player.position).keySet().stream()
                .filter(target -> !game.board.isOccupiedByOther(player, target, game.players.values()))
                .sorted(Comparator.comparingInt(Position::row).thenComparingInt(Position::col))
                .toList();
    }

    /** Connection to one player. */
    public interface Session {

        /**
         * Returns the owner of this connection.
         *
         * @return id of the player
         */
        String playerId();

        /**
         * Sends a text message.
         *
         * @param json serialized message
         */
        void send(String json);
    }

    /** Delivers messages to the current session of each player. */
    @Slf4j
    @RequiredArgsConstructor
    public static final class Bus {

        private final Map<String, Session> sessions = new ConcurrentHashMap<>();
        private final BiConsumer<Session, RuntimeException> failureHandler;

        /**
         * Registers a session and replaces an earlier session of the same player.
         *
         * @param session new connection
         */
        public void add(Session session) {
            sessions.put(session.playerId(), session);
        }

        /**
         * Sends a message to all players. A failing connection does not affect the others (ERR-06).
         *
         * @param envelope message to send
         */
        public void broadcast(Envelope envelope) {
            String json = json(envelope);
            sessions.values().forEach(session -> deliver(session, json));
        }

        /**
         * Sends a message to one player. Does nothing if the player has no session.
         *
         * @param playerId id of the recipient
         * @param envelope message to send
         */
        public void send(String playerId, Envelope envelope) {
            Session session = sessions.get(playerId);
            if (session != null) {
                deliver(session, json(envelope));
            }
        }

        /**
         * Serializes a message as defined by the protocol.
         *
         * @param envelope message to serialize
         * @return the JSON text
         */
        public String json(Envelope envelope) {
            return ProtocolMessages.mapper().writeValueAsString(ProtocolMessages.convert(envelope));
        }

        private void deliver(Session session, String json) {
            // System boundary: one broken connection must not stop the game for the other players.
            try {
                session.send(json);
            } catch (RuntimeException sendError) {
                log.warn("Message could not be delivered: player={}", session.playerId(), sendError);
                reportFailure(session, sendError);
            }
        }

        private void reportFailure(Session session, RuntimeException sendError) {
            try {
                failureHandler.accept(session, sendError);
            } catch (RuntimeException handlerError) {
                log.error("Failure handler failed: player={}", session.playerId(), handlerError);
            }
        }
    }

    /**
     * Internal message before its conversion to a protocol message.
     *
     * @param type protocol message type
     * @param data payload belonging to the type
     */
    public record Envelope(String type, Object data) {
    }

    /**
     * Payload of ERROR.
     *
     * @param errorCode       protocol error code
     * @param message         explanation for the player
     * @param correlationType type of the rejected command
     */
    public record Error(String errorCode, String message, String correlationType) {
    }

    /**
     * Payload of BONUS_USED.
     *
     * @param playerId  player who used the bonus
     * @param bonusType used bonus
     * @param details   BEAM: target {@link Position}, SWAP: id of the other player,
     *                  PUSH_FIXED: the {@link Push}, PUSH_TWICE: list of both pushes
     */
    public record BonusEffect(String playerId, BonusType bonusType, Object details) {
    }

    /**
     * Public game state, payload of GAME_STATE_UPDATE.
     *
     * @param board           board with spare tile
     * @param players         all players including those who left
     * @param currentTurnInfo current turn
     */
    public record Snapshot(BoardState board, List<PlayerState> players, TurnInfo currentTurnInfo) {
    }

    /**
     * Public board state.
     *
     * @param rows      number of rows
     * @param cols      number of columns
     * @param tiles     tiles by row and column
     * @param spareTile tile to insert next
     * @param lastPush  most recent push or null
     */
    public record BoardState(int rows, int cols, List<List<Tile>> tiles, Tile spareTile, Push lastPush) {
    }

    /**
     * Public player state.
     *
     * @param playerId               player id
     * @param username               display name
     * @param playerColor            figure color
     * @param currentPosition        figure position or null if the player has left
     * @param homePosition           home corner
     * @param remainingTreasureCount number of cards still to be collected
     * @param availableBonuses       inventory
     * @param isConnected            whether the player is connected
     * @param hasLeft                whether the player has left the game
     * @param isAiControlled         whether the client plays automatically
     */
    public record PlayerState(String playerId, String username, PlayerColor playerColor, Position currentPosition,
            Position homePosition, int remainingTreasureCount, List<BonusType> availableBonuses,
            boolean isConnected, boolean hasLeft, boolean isAiControlled) {
    }

    /**
     * Public state of the current turn.
     *
     * @param activePlayerId     player whose turn it is
     * @param turnState          current phase
     * @param turnEndTime        end of the turn
     * @param reachablePositions targets of a regular move, empty if no regular move is possible now
     * @param activeBonus        activated bonus or null
     * @param remainingPushes    pushes still to be executed
     */
    public record TurnInfo(String activePlayerId, TurnState turnState, Instant turnEndTime,
            List<Position> reachablePositions, BonusType activeBonus, int remainingPushes) {
    }
}
