package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

class TreasureSetupTest {

    private static final long SEED = 42L;
    /** Enough runs that a correct shuffle cannot give the same result every time by chance. */
    private static final int SEED_COUNT = 100;

    private static final int SMALLEST_SIZE = 3;
    private static final int DEFAULT_SIZE = 7;
    private static final int PLAYERS = 2;
    private static final int CARDS_PER_PLAYER = 6;

    private static final Bonus BONUS = new Bonus(BonusType.SWAP);

    // ------------------------------------------------------ treasures and hands

    @ParameterizedTest(name = "{0}x{1}, {2} players with {3} cards")
    @CsvSource({
            "7, 7, 2, 6",
            "7, 7, 4, 6",
            "7, 7, 1, 3",
            "7, 7, 4, 1",
            "7, 7, 2, 12",
            "7, 7, 1, 24",
            "5, 7, 3, 5",
            "7, 5, 3, 5",
            "15, 15, 4, 6"})
    @DisplayName("FA-08: The first N treasures of the catalog are placed exactly once each")
    void treasuresArePlacedExactlyOnce(int rows, int cols, int players, int cardsPerPlayer) {
        TreasureSetup setup = TreasureSetup.distribute(
                Board.createInitial(rows, cols), players, cardsPerPlayer, new Random(SEED));

        // A list instead of a set, so a treasure placed twice would be noticed.
        assertEquals(TreasureCatalog.all().subList(0, players * cardsPerPlayer),
                sortedById(treasuresOnBoard(setup.board())));
    }

    @ParameterizedTest(name = "{0} players with {1} cards")
    @CsvSource({"2, 6", "4, 6", "1, 3", "4, 1", "2, 12", "3, 8", "1, 24"})
    @DisplayName("FA-08: Every player gets the same number of cards, together all placed treasures")
    void handsContainAllPlacedTreasures(int players, int cardsPerPlayer) {
        TreasureSetup setup = TreasureSetup.distribute(
                defaultBoard(), players, cardsPerPlayer, new Random(SEED));

        assertEquals(players, setup.hands().size());
        List<Treasure> allCards = new ArrayList<>();
        for (TreasureCards hand : setup.hands()) {
            assertEquals(cardsPerPlayer, hand.remainingCount());
            allCards.addAll(hand.asList());
        }
        // Equal lists also mean that no card was dealt twice.
        assertEquals(sortedById(treasuresOnBoard(setup.board())), sortedById(allCards));
    }

    // ----------------------------------------------------------- allowed tiles

    @Test
    @DisplayName("FA-08: Corners never get a treasure, all other tiles are allowed")
    void allTilesExceptCornersCanGetTreasure() {
        int size = 5;
        // 5x5 has 25 tiles, minus the 4 corners. With 21 treasures every allowed tile is used,
        // fixed T-shaped tiles as well as mobile ones.
        int allowedTiles = 21;
        Board board = Board.createInitial(size, size);
        int last = size - 1;
        Set<Position> expected = allPositions(board);
        expected.removeAll(Set.of(new Position(0, 0), new Position(0, last),
                new Position(last, 0), new Position(last, last)));

        TreasureSetup setup =
                TreasureSetup.distribute(board, 1, allowedTiles, new Random(SEED));

        assertEquals(expected, treasurePositions(setup.board()).keySet());
    }

    @Test
    @DisplayName("FA-08: Corners stay free on a non-square board for every seed")
    void cornersStayFreeForEverySeed() {
        Board board = Board.createInitial(5, 7);
        Set<Position> corners = Set.of(new Position(0, 0), new Position(0, 6),
                new Position(4, 0), new Position(4, 6));

        for (long seed : seeds()) {
            Set<Position> used = treasurePositions(distribute(board, seed).board()).keySet();
            for (Position corner : corners) {
                assertFalse(used.contains(corner), "Treasure on corner " + corner);
            }
        }
    }

    @Test
    @DisplayName("FA-08: The spare tile gets no treasure and stays unchanged")
    void spareTileStaysUnchanged() {
        Board board = Board.of(grid(SMALLEST_SIZE, SMALLEST_SIZE), bonusTile());
        // All 5 allowed tiles of a 3x3 board are used, so only the spare tile would be left.
        int allowedTiles = 5;

        TreasureSetup setup =
                TreasureSetup.distribute(board, 1, allowedTiles, new Random(SEED));

        assertEquals(contentOf(board.getSpareTile()), contentOf(setup.board().getSpareTile()));
    }

    @Test
    @DisplayName("FA-08: Tiles with a bonus get no treasure and keep their bonus")
    void tilesWithBonusGetNoTreasure() {
        // Bonuses on 2 of the 5 allowed tiles leave exactly 3 tiles for treasures.
        List<List<Tile>> tiles = grid(SMALLEST_SIZE, SMALLEST_SIZE);
        tiles.get(0).set(1, bonusTile());
        tiles.get(1).set(1, bonusTile());
        Board board = Board.of(tiles, plainTile());

        Board result = TreasureSetup.distribute(board, 1, 3, new Random(SEED)).board();

        assertEquals(Set.of(new Position(1, 0), new Position(1, 2), new Position(2, 1)),
                treasurePositions(result).keySet());
        assertEquals(Optional.of(BONUS), tileAt(result, new Position(0, 1)).getBonus());
        assertEquals(Optional.of(BONUS), tileAt(result, new Position(1, 1)).getBonus());
        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(board, 1, 4, new Random(SEED)));
    }

    @Test
    @DisplayName("FA-08: Tiles that already have a treasure keep it and get no other")
    void tilesWithTreasureKeepIt() {
        // The id 23 is not among the 4 distributed treasures 0 to 3.
        Treasure existing = new Treasure(23, "Existing");
        Position occupied = new Position(1, 1);
        List<List<Tile>> tiles = grid(SMALLEST_SIZE, SMALLEST_SIZE);
        tiles.get(occupied.row()).set(occupied.column(), tile(existing, null));
        Board board = Board.of(tiles, plainTile());

        Board result = TreasureSetup.distribute(board, 1, 4, new Random(SEED)).board();

        assertEquals(Optional.of(existing), tileAt(result, occupied).getTreasure());
        // 4 of the 5 allowed tiles were free, so a fifth treasure does not fit.
        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(board, 1, 5, new Random(SEED)));
    }

    // ---------------------------------------------------------- unchanged parts

    @Test
    @DisplayName("FA-08: Apart from the treasures the board content stays the same")
    void boardContentStaysTheSameExceptTreasures() {
        Board board = mixedBoard();

        Board result = distribute(board, SEED).board();

        assertEquals(board.getRows(), result.getRows());
        assertEquals(board.getCols(), result.getCols());
        for (Position position : allPositions(board)) {
            TileContent before = contentOf(tileAt(board, position));
            TileContent after = contentOf(tileAt(result, position));
            assertEquals(before, after.withoutTreasure(), "Tile at " + position);
        }
        assertEquals(contentOf(board.getSpareTile()), contentOf(result.getSpareTile()));
    }

    @Test
    @DisplayName("FA-08: The resulting board has no lastPush, even if the original has one")
    void resultHasNoLastPush() {
        Board pushed = defaultBoard()
                .push(new Push(1, 0, Rotation.ROTATION_0, Direction.RIGHT));

        assertEquals(Optional.empty(), distribute(defaultBoard(), SEED).board().getLastPush());
        assertEquals(Optional.empty(), distribute(pushed, SEED).board().getLastPush());
    }

    @Test
    @DisplayName("FA-08: The original board stays unchanged")
    void originalBoardStaysUnchanged() {
        Push push = new Push(1, 0, Rotation.ROTATION_0, Direction.RIGHT);
        Board original = defaultBoard().push(push);
        List<List<TileContent>> tilesBefore = contentsOf(original);
        TileContent spareBefore = contentOf(original.getSpareTile());

        distribute(original, SEED);

        assertEquals(tilesBefore, contentsOf(original));
        assertEquals(spareBefore, contentOf(original.getSpareTile()));
        assertEquals(Optional.of(push), original.getLastPush());
    }

    // -------------------------------------------------------------- randomness

    @Test
    @DisplayName("FA-08: The same seed gives the same positions and hands")
    void sameSeedGivesSameResult() {
        for (long seed : seeds()) {
            TreasureSetup first = distribute(defaultBoard(), seed);
            TreasureSetup second = distribute(defaultBoard(), seed);

            assertEquals(treasurePositions(first.board()), treasurePositions(second.board()));
            assertEquals(cardsOf(first), cardsOf(second));
        }
    }

    @Test
    @DisplayName("FA-08: Different seeds place a treasure on different tiles")
    void treasurePositionsAreRandom() {
        Set<Position> positionsOfFirstTreasure = new HashSet<>();
        Set<Set<Position>> usedTiles = new HashSet<>();
        Treasure firstTreasure = TreasureCatalog.all().getFirst();

        for (long seed : seeds()) {
            Map<Position, Treasure> placed =
                    treasurePositions(distribute(defaultBoard(), seed).board());
            usedTiles.add(Set.copyOf(placed.keySet()));
            placed.forEach((position, treasure) -> {
                if (treasure.equals(firstTreasure)) {
                    positionsOfFirstTreasure.add(position);
                }
            });
        }

        assertTrue(positionsOfFirstTreasure.size() > 1, "Treasure 0 always has the same place");
        assertTrue(usedTiles.size() > 1, "Always the same tiles are used");
    }

    @Test
    @DisplayName("FA-08: Different seeds give a player different treasures")
    void assignmentToPlayersIsRandom() {
        Set<Set<Treasure>> handsOfFirstPlayer = new HashSet<>();

        for (long seed : seeds()) {
            TreasureSetup setup = distribute(defaultBoard(), seed);
            handsOfFirstPlayer.add(Set.copyOf(cardsOf(setup).getFirst()));
        }

        assertTrue(handsOfFirstPlayer.size() > 1, "The first player always gets the same cards");
    }

    @Test
    @DisplayName("FA-08: Different seeds give the cards of a hand a different order")
    void orderOfCardsIsRandom() {
        // With a single player the set of cards is always the same, only the order can differ.
        Set<List<Treasure>> orders = new HashSet<>();

        for (long seed : seeds()) {
            TreasureSetup setup = TreasureSetup.distribute(
                    defaultBoard(), 1, CARDS_PER_PLAYER, new Random(seed));
            orders.add(cardsOf(setup).getFirst());
        }

        assertTrue(orders.size() > 1, "The cards always have the same order");
    }

    // --------------------------------------------------------- no cards at all

    @ParameterizedTest(name = "{0} players")
    @ValueSource(ints = {1, 2, 3, 4})
    @DisplayName("FA-08: With 0 cards all hands are empty and the board content is unchanged")
    void zeroCardsPlaceNoTreasures(int players) {
        Board board = mixedBoard();

        TreasureSetup setup = TreasureSetup.distribute(board, players, 0, new Random(SEED));

        assertEquals(players, setup.hands().size());
        for (TreasureCards hand : setup.hands()) {
            assertEquals(List.of(), hand.asList());
        }
        assertEquals(List.of(), treasuresOnBoard(setup.board()));
        assertEquals(contentsOf(board), contentsOf(setup.board()));
        assertEquals(contentOf(board.getSpareTile()), contentOf(setup.board().getSpareTile()));
    }

    // ------------------------------------------------------------- constructor

    @Test
    @DisplayName("FA-08: The list of hands cannot be modified")
    void handsAreUnmodifiable() {
        TreasureCards other = TreasureCards.of(List.of());
        // distribute and the constructor must both give an unmodifiable list.
        List<TreasureSetup> setups = List.of(distribute(defaultBoard(), SEED),
                new TreasureSetup(defaultBoard(), new ArrayList<>(List.of(other))));

        for (TreasureSetup setup : setups) {
            List<TreasureCards> hands = setup.hands();
            assertThrows(UnsupportedOperationException.class, () -> hands.set(0, other));
            assertThrows(UnsupportedOperationException.class, () -> hands.add(other));
            assertThrows(UnsupportedOperationException.class, () -> hands.remove(0));
        }
    }

    @Test
    @DisplayName("FA-08: Changing the passed hands later does not change the setup")
    void laterChangesOfPassedHandsDoNotChangeSetup() {
        TreasureCards hand = TreasureCards.of(TreasureCatalog.all().subList(0, 1));
        List<TreasureCards> passed = new ArrayList<>(List.of(hand));
        TreasureSetup setup = new TreasureSetup(defaultBoard(), passed);

        passed.clear();

        assertEquals(List.of(hand), setup.hands());
    }

    @Test
    @DisplayName("FA-08: Null hands are rejected")
    void nullHandsAreRejected() {
        Board board = defaultBoard();

        assertThrows(IllegalArgumentException.class, () -> new TreasureSetup(board, null));
    }

    // -------------------------------------------------------------- validation

    @Test
    @DisplayName("FA-08: A null board is rejected")
    void nullBoardIsRejected() {
        Random random = new Random(SEED);

        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(null, PLAYERS, CARDS_PER_PLAYER, random));
    }

    @ParameterizedTest(name = "{0} cards per player")
    @ValueSource(ints = {0, CARDS_PER_PLAYER})
    @DisplayName("FA-08: A null random is rejected, even if there is nothing to shuffle")
    void nullRandomIsRejected(int cardsPerPlayer) {
        Board board = defaultBoard();

        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(board, PLAYERS, cardsPerPlayer, null));
    }

    @ParameterizedTest(name = "{0} players with {1} cards")
    @CsvSource({
            // Player count outside 1 to 4
            "-1, 1", "0, 1", "5, 1", "0, 0", "5, 0",
            // Negative number of cards
            "1, -1", "4, -1",
            // More than 24 treasures
            "4, 7", "1, 25", "3, 9", "2, 13",
            // 4 * 2^30 overflows to 0 in int arithmetic
            "4, 1073741824"})
    @DisplayName("FA-08: Invalid player and card counts are rejected")
    void invalidCountsAreRejected(int players, int cardsPerPlayer) {
        // 15x15 has enough tiles, so only the counts can be the reason.
        Board board = Board.createInitial(15, 15);
        Random random = new Random(SEED);

        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(board, players, cardsPerPlayer, random));
    }

    @Test
    @DisplayName("FA-08: Exactly as many treasures as allowed tiles fit on the board")
    void treasuresFitExactlyOnSmallestBoard() {
        // 3x3 has 9 tiles, minus the 4 corners: 5 allowed tiles.
        int allowedTiles = 5;

        TreasureSetup setup = TreasureSetup.distribute(
                smallestBoard(), 1, allowedTiles, new Random(SEED));

        assertEquals(allowedTiles, treasuresOnBoard(setup.board()).size());
    }

    @ParameterizedTest(name = "{0} players with {1} cards")
    @CsvSource({"1, 6", "2, 3", "2, 6"})
    @DisplayName("FA-08: More treasures than allowed tiles are rejected")
    void tooFewAllowedTilesAreRejected(int players, int cardsPerPlayer) {
        // 3x3 has only 5 allowed tiles (9 minus 4 corners), but at least 6 are needed.
        Board board = smallestBoard();
        Random random = new Random(SEED);

        assertThrows(IllegalArgumentException.class,
                () -> TreasureSetup.distribute(board, players, cardsPerPlayer, random));
    }

    // ----------------------------------------------------------------- helpers

    private static TreasureSetup distribute(Board board, long seed) {
        return TreasureSetup.distribute(board, PLAYERS, CARDS_PER_PLAYER, new Random(seed));
    }

    /** Fixed list of well spread seeds; small consecutive seeds give similar first values. */
    private static long[] seeds() {
        return new Random(SEED).longs(SEED_COUNT).toArray();
    }

    private static Board defaultBoard() {
        return Board.createInitial(DEFAULT_SIZE, DEFAULT_SIZE);
    }

    private static Board smallestBoard() {
        return Board.createInitial(SMALLEST_SIZE, SMALLEST_SIZE);
    }

    /** 5x7 board with different shapes, rotations, fixed tiles and some bonuses. */
    private static Board mixedBoard() {
        int rows = 5;
        int cols = 7;
        List<List<Direction>> shapes = List.of(
                List.of(Direction.UP, Direction.DOWN),
                List.of(Direction.UP, Direction.RIGHT),
                List.of(Direction.LEFT, Direction.UP, Direction.RIGHT));
        Rotation[] rotations = Rotation.values();
        int bonusInterval = 5;
        List<List<Tile>> tiles = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            List<Tile> rowTiles = new ArrayList<>();
            for (int column = 0; column < cols; column++) {
                int index = row * cols + column;
                rowTiles.add(new Tile(shapes.get(index % shapes.size()),
                        rotations[index % rotations.length],
                        null, index % bonusInterval == 0 ? BONUS : null,
                        row % 2 == 0 && column % 2 == 0));
            }
            tiles.add(rowTiles);
        }
        return Board.of(tiles, bonusTile());
    }

    /** Mutable grid of tiles without treasure and bonus. */
    private static List<List<Tile>> grid(int rows, int cols) {
        List<List<Tile>> tiles = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            List<Tile> rowTiles = new ArrayList<>();
            for (int column = 0; column < cols; column++) {
                rowTiles.add(plainTile());
            }
            tiles.add(rowTiles);
        }
        return tiles;
    }

    private static Tile plainTile() {
        return tile(null, null);
    }

    private static Tile bonusTile() {
        return tile(null, BONUS);
    }

    private static Tile tile(Treasure treasure, Bonus bonus) {
        return new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, treasure, bonus, false);
    }

    private static Tile tileAt(Board board, Position position) {
        return board.getTiles().get(position.row()).get(position.column());
    }

    private static Set<Position> allPositions(Board board) {
        Set<Position> positions = new HashSet<>();
        for (int row = 0; row < board.getRows(); row++) {
            for (int column = 0; column < board.getCols(); column++) {
                positions.add(new Position(row, column));
            }
        }
        return positions;
    }

    private static Map<Position, Treasure> treasurePositions(Board board) {
        Map<Position, Treasure> treasures = new HashMap<>();
        for (Position position : allPositions(board)) {
            tileAt(board, position).getTreasure()
                    .ifPresent(treasure -> treasures.put(position, treasure));
        }
        return treasures;
    }

    private static List<Treasure> treasuresOnBoard(Board board) {
        return List.copyOf(treasurePositions(board).values());
    }

    private static List<Treasure> sortedById(List<Treasure> treasures) {
        return treasures.stream().sorted(Comparator.comparingInt(Treasure::id)).toList();
    }

    private static List<List<Treasure>> cardsOf(TreasureSetup setup) {
        return setup.hands().stream().map(TreasureCards::asList).toList();
    }

    private static List<List<TileContent>> contentsOf(Board board) {
        return board.getTiles().stream()
                .map(row -> row.stream().map(TreasureSetupTest::contentOf).toList())
                .toList();
    }

    private static TileContent contentOf(Tile tile) {
        return new TileContent(Set.copyOf(tile.getEntrances()), tile.getRotation(),
                tile.getTreasure(), tile.getBonus(), tile.isFixed());
    }

    /** Comparable view of a tile, because Tile does not define equals. */
    private record TileContent(Set<Direction> entrances, Rotation rotation,
                               Optional<Treasure> treasure, Optional<Bonus> bonus,
                               boolean fixed) {

        private TileContent withoutTreasure() {
            return new TileContent(entrances, rotation, Optional.empty(), bonus, fixed);
        }
    }
}
