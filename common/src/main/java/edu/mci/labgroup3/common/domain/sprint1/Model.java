package edu.mci.labgroup3.common.domain.sprint1;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.TurnState;

/**
 * Domain types of a running game. {@link Game} and {@link Player} are mutable state holders;
 * the rules that change them live in {@link Board} and in the game server.
 * They are not thread-safe: all access to one game must be serialized by the caller.
 */
public final class Model {

    private Model() {
    }

    /**
     * Returns the side facing the given one.
     *
     * @param direction side to mirror
     * @return the opposite side
     */
    public static Direction getOpposite(Direction direction) {
        return turnClockwise(direction, 2);
    }

    private static Direction turnClockwise(Direction direction, int quarterTurns) {
        // Direction is declared in clockwise order: LEFT, UP, RIGHT, DOWN.
        Direction[] sides = Direction.values();
        return sides[Math.floorMod(direction.ordinal() + quarterTurns, sides.length)];
    }

    /**
     * A field on the board, origin top left. May lie outside of a concrete board.
     *
     * @param row row index
     * @param col column index
     */
    public record Position(int row, int col) {

        /**
         * Returns the adjacent field.
         *
         * @param direction side on which the neighbor lies
         * @return the neighboring position, possibly outside of the board
         */
        public Position getNeighbor(Direction direction) {
            return switch (direction) {
                case LEFT -> new Position(row, col - 1);
                case UP -> new Position(row - 1, col);
                case RIGHT -> new Position(row, col + 1);
                case DOWN -> new Position(row + 1, col);
            };
        }
    }

    /**
     * Insertion of the spare tile. Deliberately unvalidated, because it carries client input;
     * {@link Board#push} rejects illegal values with {@link ErrorCode#INVALID_PUSH}.
     *
     * @param row       row of the insertion position
     * @param col       column of the insertion position
     * @param rotation  absolute orientation of the inserted tile in clockwise quarter turns
     * @param direction direction of movement into the board
     */
    public record Push(int row, int col, int rotation, Direction direction) {
    }

    /**
     * A treasure.
     *
     * @param id   common treasure id, 0 to 23
     * @param name name for server-side use only, never sent to clients
     */
    public record Treasure(int id, String name) {

        private static final int MAX_ID = 23;

        /**
         * Creates a treasure.
         *
         * @throws IllegalArgumentException if the id is outside 0 to 23 or the name is missing
         */
        public Treasure {
            if (id < 0 || id > MAX_ID) {
                throw new IllegalArgumentException("Treasure id must be between 0 and " + MAX_ID + ", got: " + id);
            }
            if (name == null) {
                throw new IllegalArgumentException("Treasure name must not be null");
            }
        }
    }

    /**
     * An immutable tile.
     *
     * @param entrances open sides in the current orientation
     * @param rotation  absolute orientation in clockwise quarter turns, 0 to 3
     * @param treasure  treasure on the tile or null
     * @param bonus     bonus on the tile or null
     * @param fixed     whether the tile lies on a fixed field
     */
    public record Tile(Set<Direction> entrances, int rotation, Treasure treasure, BonusType bonus, boolean fixed) {

        /**
         * Creates a tile.
         *
         * @throws IllegalArgumentException if the rotation is outside 0 to 3 or the tile would carry
         *                                  both a treasure and a bonus
         */
        public Tile {
            if (!isValidRotation(rotation)) {
                throw new IllegalArgumentException("Rotation must be between 0 and 3, got: " + rotation);
            }
            if (treasure != null && bonus != null) {
                throw new IllegalArgumentException("A tile cannot carry both a treasure and a bonus");
            }
            EnumSet<Direction> copy = EnumSet.noneOf(Direction.class);
            copy.addAll(entrances);
            entrances = Collections.unmodifiableSet(copy);
        }

        /**
         * Returns this tile in the given absolute orientation.
         *
         * @param targetRotation orientation in clockwise quarter turns, 0 to 3
         * @return the oriented tile
         * @throws IllegalArgumentException if the rotation is outside 0 to 3
         */
        public Tile orient(int targetRotation) {
            EnumSet<Direction> turned = EnumSet.noneOf(Direction.class);
            for (Direction entrance : entrances) {
                turned.add(turnClockwise(entrance, targetRotation - rotation));
            }
            return new Tile(turned, targetRotation, treasure, bonus, fixed);
        }

        Tile withFixed(boolean isFixed) {
            return new Tile(entrances, rotation, treasure, bonus, isFixed);
        }

        static boolean isValidRotation(int rotation) {
            return rotation >= 0 && rotation <= 3;
        }
    }

    /** A participant with figure, secret cards, inventory and statistics. */
    public static final class Player {

        public final String id;
        public final String username;
        public final PlayerColor color;
        public final Position home;
        /** Secret for reconnecting; must never be logged or sent to other players. */
        public final String identifierToken;
        /** Secret treasure cards still to be collected, the first one is the active card. */
        public final List<Treasure> cards;
        public final List<BonusType> bonuses = new ArrayList<>();
        public final List<String> achievements = new ArrayList<>();
        /** Null exactly when the player has left and the figure was removed. */
        public Position position;
        public boolean connected = true;
        public boolean left;
        public boolean aiControlled;
        public int collected;
        public int treasurePoints;
        public int achievementPoints;
        public int steps;
        public int pushes;
        public int blockedPaths;

        /**
         * Creates a connected player.
         *
         * @param id              unique player id
         * @param username        display name
         * @param color           name of a {@link PlayerColor}
         * @param position        start position of the figure
         * @param home            home corner
         * @param identifierToken secret token for reconnecting
         * @param cards           treasure cards in the order in which they must be collected
         * @throws IllegalArgumentException if the color is unknown
         */
        public Player(String id, String username, String color, Position position, Position home,
                String identifierToken, List<Treasure> cards) {
            this.id = id;
            this.username = username;
            this.color = PlayerColor.valueOf(color);
            this.position = position;
            this.home = home;
            this.identifierToken = identifierToken;
            this.cards = new ArrayList<>(cards);
        }
    }

    /** State of a running game including the current turn. Implements FA-11 and FA-14. */
    public static final class Game {

        /** The protocol defines an unlimited game as ending 24 hours after its start. */
        public static final Duration UNLIMITED_DURATION = Duration.ofHours(24);

        public final Board board;
        /** Players by id in turn order. */
        public final Map<String, Player> players;
        public final Clock clock;
        /** Time at which the whole game ends. */
        public final Instant endTime;
        /** Pushes executed in the current turn, in execution order. */
        public final List<Push> turnPushes = new ArrayList<>();
        /** Id of the player whose turn it is. */
        public String active;
        public TurnState phase;
        /** Bonus activated in the current turn or null. */
        public BonusType activeBonus;
        public int remainingPushes;
        /** Identifies the current turn, so that timers of earlier turns can be recognized. */
        public long turnId;
        /** Time at which the current turn ends. */
        public Instant deadline;
        public boolean ended;

        private final Duration turnDuration;

        /**
         * Starts a game without a game time limit.
         *
         * @param board        initial board
         * @param players      players in turn order
         * @param clock        server time
         * @param turnDuration time limit per turn
         * @throws IllegalArgumentException if there are no players or duplicate player ids
         */
        public Game(Board board, List<Player> players, Clock clock, Duration turnDuration) {
            this(board, players, clock, turnDuration, UNLIMITED_DURATION);
        }

        /**
         * Starts a game with the turn of the first player.
         *
         * @param board        initial board
         * @param players      players in turn order
         * @param clock        server time
         * @param turnDuration time limit per turn
         * @param gameDuration time limit of the whole game
         * @throws IllegalArgumentException if there are no players or duplicate player ids
         */
        public Game(Board board, List<Player> players, Clock clock, Duration turnDuration, Duration gameDuration) {
            if (players.isEmpty()) {
                throw new IllegalArgumentException("A game needs players");
            }
            Map<String, Player> playersById = new LinkedHashMap<>();
            for (Player player : players) {
                if (playersById.put(player.id, player) != null) {
                    throw new IllegalArgumentException("Duplicate player id: " + player.id);
                }
            }
            this.board = board;
            this.players = Collections.unmodifiableMap(playersById);
            this.clock = clock;
            this.turnDuration = turnDuration;
            this.endTime = clock.instant().plus(gameDuration);
            startTurn(players.getFirst().id);
        }

        /**
         * Returns a player.
         *
         * @param playerId id of the player
         * @return the player
         * @throws IllegalArgumentException if the id is unknown
         */
        public Player player(String playerId) {
            Player player = players.get(playerId);
            if (player == null) {
                throw new IllegalArgumentException("Unknown player: " + playerId);
            }
            return player;
        }

        /** Ends the current turn and starts the turn of the next player who has not left. */
        public void advanceToNextPlayer() {
            List<String> order = List.copyOf(players.keySet());
            int current = order.indexOf(active);
            for (int offset = 1; offset <= order.size(); offset++) {
                String candidate = order.get((current + offset) % order.size());
                if (!player(candidate).left) {
                    startTurn(candidate);
                    return;
                }
            }
            throw new IllegalStateException("No player left to continue the game");
        }

        private void startTurn(String playerId) {
            active = playerId;
            phase = TurnState.WAITING_FOR_BONUS_USE;
            activeBonus = null;
            remainingPushes = 1;
            turnPushes.clear();
            turnId++;
            deadline = clock.instant().plus(turnDuration);
        }
    }

    /** Signals a rule violation that is reported to the causing client as an ERROR message. */
    public static final class RuleError extends RuntimeException {

        public final ErrorCode code;

        /**
         * Creates a rule violation.
         *
         * @param code    protocol error code
         * @param message explanation for the player
         */
        public RuleError(ErrorCode code, String message) {
            super(message);
            this.code = code;
        }
    }
}
