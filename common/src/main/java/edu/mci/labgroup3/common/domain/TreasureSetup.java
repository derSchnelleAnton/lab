package edu.mci.labgroup3.common.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * The result of distributing treasures at the start of a game.
 *
 * @param board the board with the treasures placed on its tiles
 * @param hands the secret treasure cards, one entry per player
 */
public record TreasureSetup(Board board, List<TreasureCards> hands) {

    private static final int MIN_PLAYERS = 1;
    private static final int MAX_PLAYERS = 4;
    private static final int MAX_TREASURES = 24;

    /**
     * Creates a validated setup.
     *
     * @throws IllegalArgumentException if board or hands is null, or hands contains null
     */
    public TreasureSetup {
        if (board == null || hands == null) {
            throw new IllegalArgumentException("Board and hands must not be null");
        }
        if (hands.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Hands must not contain null");
        }
        hands = List.copyOf(hands);
    }

    /**
     * Places {@code playerCount * cardsPerPlayer} treasures with the ids 0 to N-1 on distinct
     * random tiles and deals them as cards to the players. The four corners (home corners), the
     * spare tile and tiles that already carry a treasure or a bonus get no treasure. The board
     * should not already carry treasures with the ids 0 to N-1. The result has no last push.
     *
     * @param board          the board to place the treasures on; it is not changed
     * @param playerCount    number of players, 1 to 4
     * @param cardsPerPlayer number of cards per player, 0 or more
     * @param random         the source of randomness, a fixed seed gives a fixed result
     * @return the new board and the cards of each player
     * @throws IllegalArgumentException if board or random is null, a count is out of range,
     *                                  more than 24 treasures are requested or the board has too
     *                                  few free tiles
     */
    public static TreasureSetup distribute(Board board, int playerCount, int cardsPerPlayer,
                                           Random random) {
        if (board == null || random == null) {
            throw new IllegalArgumentException("Board and random must not be null");
        }
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException("Player count must be between " + MIN_PLAYERS
                    + " and " + MAX_PLAYERS + ", got: " + playerCount);
        }
        if (cardsPerPlayer < 0) {
            throw new IllegalArgumentException(
                    "Cards per player must not be negative, got: " + cardsPerPlayer);
        }
        long total = (long) playerCount * cardsPerPlayer;
        if (total > MAX_TREASURES) {
            throw new IllegalArgumentException(
                    "At most " + MAX_TREASURES + " treasures exist, requested: " + total);
        }
        List<Position> free = freePositions(board);
        if (total > free.size()) {
            throw new IllegalArgumentException("The board has " + free.size()
                    + " free tiles, but " + total + " treasures are to be placed");
        }

        Collections.shuffle(free, random);
        List<Treasure> treasures = new ArrayList<>(TreasureCatalog.all().subList(0, (int) total));
        List<List<Tile>> tiles = new ArrayList<>();
        for (List<Tile> row : board.getTiles()) {
            tiles.add(new ArrayList<>(row));
        }
        for (int i = 0; i < treasures.size(); i++) {
            Position position = free.get(i);
            Tile tile = tiles.get(position.row()).get(position.column());
            tiles.get(position.row()).set(position.column(), new Tile(tile.getEntrances(),
                    tile.getRotation(), treasures.get(i), null, tile.isFixed()));
        }

        Collections.shuffle(treasures, random);
        List<TreasureCards> hands = new ArrayList<>();
        for (int player = 0; player < playerCount; player++) {
            hands.add(TreasureCards.of(
                    treasures.subList(player * cardsPerPlayer, (player + 1) * cardsPerPlayer)));
        }
        return new TreasureSetup(Board.of(tiles, board.getSpareTile()), hands);
    }

    /** Positions of all tiles that are no corner and carry neither a treasure nor a bonus. */
    private static List<Position> freePositions(Board board) {
        List<Position> free = new ArrayList<>();
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                Tile tile = board.getTiles().get(row).get(col);
                boolean corner = (row == 0 || row == board.getRows() - 1)
                        && (col == 0 || col == board.getCols() - 1);
                if (!corner && tile.getTreasure().isEmpty() && tile.getBonus().isEmpty()) {
                    free.add(new Position(row, col));
                }
            }
        }
        return free;
    }
}
