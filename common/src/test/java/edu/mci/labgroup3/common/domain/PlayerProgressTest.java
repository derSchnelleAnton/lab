package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;

/**
 * Most tests use this 3x3 board (see {@link #treasureBoard()}):
 * <pre>
 *   home    FIRST   empty
 *   FOREIGN SECOND  bonus
 *   empty   THIRD   empty
 * </pre>
 * All tiles are open to UP and DOWN only, so different columns are not connected.
 */
class PlayerProgressTest {

    private static final int BOARD_SIZE = 3;

    private static final Treasure FIRST = new Treasure(9, "First");
    private static final Treasure SECOND = new Treasure(2, "Second");
    private static final Treasure THIRD = new Treasure(17, "Third");
    /** Lies on the board, but is not on the player's cards. */
    private static final Treasure FOREIGN = new Treasure(5, "Foreign");

    private static final Position HOME = new Position(0, 0);
    private static final Position FIRST_FIELD = new Position(0, 1);
    private static final Position SECOND_FIELD = new Position(1, 1);
    private static final Position THIRD_FIELD = new Position(2, 1);
    private static final Position FOREIGN_FIELD = new Position(1, 0);
    private static final Position BONUS_FIELD = new Position(1, 2);
    private static final Position EMPTY_FIELD = new Position(0, 2);
    private static final Position OTHER_CORNER = new Position(2, 2);

    // -------------------------------------------------------------- collecting

    @Test
    @DisplayName("FA-13: Moving onto the current treasure collects it and reveals the next card")
    void currentTreasureIsCollected() {
        PlayerProgress.MoveResult result =
                atHome(FIRST, SECOND, THIRD).moveTo(FIRST_FIELD, treasureBoard());

        assertEquals(Optional.of(FIRST), result.collected());
        assertProgress(FIRST_FIELD, List.of(SECOND, THIRD), result.progress());
        assertEquals(Optional.of(SECOND), result.progress().cards().current());
    }

    @Test
    @DisplayName("FA-13: Moving onto a field without treasure collects nothing")
    void fieldWithoutTreasureCollectsNothing() {
        assertNothingCollected(EMPTY_FIELD);
    }

    @Test
    @DisplayName("FA-13: The treasure of a later card is not collected")
    void treasureOfLaterCardIsNotCollected() {
        assertNothingCollected(SECOND_FIELD);
        assertNothingCollected(THIRD_FIELD);
    }

    @Test
    @DisplayName("FA-13: A treasure that is not on the player's cards is not collected")
    void foreignTreasureIsNotCollected() {
        assertNothingCollected(FOREIGN_FIELD);
    }

    @Test
    @DisplayName("FA-13: Moving onto a bonus collects no treasure")
    void bonusFieldCollectsNoTreasure() {
        assertNothingCollected(BONUS_FIELD);
    }

    @Test
    @DisplayName("FA-13: Without cards no treasure is collected")
    void nothingIsCollectedWithoutCards() {
        PlayerProgress.MoveResult result = atHome().moveTo(FIRST_FIELD, treasureBoard());

        assertEquals(Optional.empty(), result.collected());
        assertProgress(FIRST_FIELD, List.of(), result.progress());
    }

    @Test
    @DisplayName("FA-13: Treasures are compared by id, not by name")
    void treasuresAreComparedById() {
        Treasure sameIdOtherName = new Treasure(FIRST.id(), "Other name");

        PlayerProgress.MoveResult result =
                atHome(sameIdOtherName, SECOND).moveTo(FIRST_FIELD, treasureBoard());

        assertEquals(Optional.of(FIRST.id()), result.collected().map(Treasure::id));
        assertProgress(FIRST_FIELD, List.of(SECOND), result.progress());
    }

    @Test
    @DisplayName("FA-13: The collected treasure is the one of the card, not the one of the tile")
    void collectedTreasureIsTheOneOfTheCard() {
        // Same id as the treasure on the tile, so only the name tells the two apart.
        Treasure cardTreasure = new Treasure(FIRST.id(), "Name on the card");

        PlayerProgress.MoveResult result =
                atHome(cardTreasure).moveTo(FIRST_FIELD, treasureBoard());

        assertEquals(Optional.of(cardTreasure), result.collected());
    }

    @Test
    @DisplayName("FA-13: Several moves collect all treasures in card order")
    void severalMovesCollectAllTreasuresInOrder() {
        Board board = treasureBoard();

        PlayerProgress.MoveResult first =
                atHome(FIRST, SECOND, THIRD).moveTo(FIRST_FIELD, board);
        PlayerProgress.MoveResult second = first.progress().moveTo(SECOND_FIELD, board);
        PlayerProgress.MoveResult third = second.progress().moveTo(THIRD_FIELD, board);

        assertEquals(Optional.of(FIRST), first.collected());
        assertEquals(Optional.of(SECOND), second.collected());
        assertEquals(Optional.of(THIRD), third.collected());
        assertProgress(THIRD_FIELD, List.of(), third.progress());
    }

    @Test
    @DisplayName("FA-13: A treasure is not collected again when the field is entered again")
    void collectedTreasureIsNotCollectedAgain() {
        Board board = treasureBoard();
        PlayerProgress afterFirst =
                atHome(FIRST, SECOND).moveTo(FIRST_FIELD, board).progress();

        PlayerProgress.MoveResult again = afterFirst
                .moveTo(EMPTY_FIELD, board).progress()
                .moveTo(FIRST_FIELD, board);

        assertEquals(Optional.empty(), again.collected());
        assertProgress(FIRST_FIELD, List.of(SECOND), again.progress());
    }

    @Test
    @DisplayName("FA-13: The treasure stays on its tile and the board is not changed")
    void collectingDoesNotChangeBoard() {
        Board board = treasureBoard();
        List<List<Tile>> tilesBefore = List.copyOf(board.getTiles());
        Tile spareBefore = board.getSpareTile();

        atHome(FIRST, SECOND).moveTo(FIRST_FIELD, board);

        // Tiles are immutable and have no equals, so this checks for the same tile instances.
        assertEquals(tilesBefore, board.getTiles());
        assertEquals(spareBefore, board.getSpareTile());
        assertEquals(Optional.empty(), board.getLastPush());
        assertEquals(Optional.of(FIRST), board.getTiles()
                .get(FIRST_FIELD.row()).get(FIRST_FIELD.column()).getTreasure());
    }

    @Test
    @DisplayName("FA-13: moveTo leaves the original progress unchanged")
    void moveToLeavesOriginalUnchanged() {
        PlayerProgress original = atHome(FIRST, SECOND);

        original.moveTo(FIRST_FIELD, treasureBoard());

        assertProgress(HOME, List.of(FIRST, SECOND), original);
    }

    @Test
    @DisplayName("FA-13: moveTo does not check reachability, this is the server's task")
    void moveToDoesNotCheckReachability() {
        Board board = treasureBoard();
        // Precondition: the treasure lies in another column, which is not connected to home.
        assertFalse(board.reachablePositions(HOME).contains(FIRST_FIELD));

        PlayerProgress.MoveResult result = atHome(FIRST).moveTo(FIRST_FIELD, board);

        assertEquals(Optional.of(FIRST), result.collected());
        assertEquals(FIRST_FIELD, result.progress().position());
    }

    // ----------------------------------------------------------------- winning

    @Test
    @DisplayName("FA-33: A player with cards has not won at the start")
    void playerWithCardsHasNotWonAtStart() {
        assertFalse(atHome(FIRST).hasWon());
    }

    @Test
    @DisplayName("FA-33: Collecting the last treasure wins only after returning home")
    void playerWinsAfterReturningHome() {
        Board board = treasureBoard();

        PlayerProgress.MoveResult lastTreasure = atHome(FIRST).moveTo(FIRST_FIELD, board);
        assertEquals(Optional.of(FIRST), lastTreasure.collected());
        assertEquals(0, lastTreasure.progress().cards().remainingCount());
        assertFalse(lastTreasure.progress().hasWon());

        PlayerProgress.MoveResult backHome = lastTreasure.progress().moveTo(HOME, board);
        assertEquals(Optional.empty(), backHome.collected());
        assertTrue(backHome.progress().hasWon());
    }

    @Test
    @DisplayName("FA-33: Collecting the last treasure on the own home corner wins immediately")
    void lastTreasureOnHomeCornerWinsImmediately() {
        // TreasureSetup.distribute never places a treasure on a corner, so build it by hand.
        List<List<Tile>> tiles = grid(BOARD_SIZE, BOARD_SIZE);
        place(tiles, HOME, tile(FIRST, null));
        Board board = Board.of(tiles, plainTile());
        PlayerProgress awayFromHome = new PlayerProgress(EMPTY_FIELD, HOME, cards(FIRST));
        assertFalse(awayFromHome.hasWon());

        PlayerProgress.MoveResult result = awayFromHome.moveTo(HOME, board);

        assertEquals(Optional.of(FIRST), result.collected());
        assertTrue(result.progress().hasWon());
    }

    @Test
    @DisplayName("FA-33: Returning home with open cards does not win")
    void returningHomeWithOpenCardsDoesNotWin() {
        Board board = treasureBoard();

        PlayerProgress backHome = atHome(FIRST, SECOND)
                .moveTo(FIRST_FIELD, board).progress()
                .moveTo(HOME, board).progress();

        assertProgress(HOME, List.of(SECOND), backHome);
        assertFalse(backHome.hasWon());
    }

    @Test
    @DisplayName("FA-33: Without cards a player on the home corner has won immediately")
    void playerWithoutCardsHasWonAtHome() {
        // A new instance ensures that positions are compared by value.
        Position sameAsHome = new Position(HOME.row(), HOME.column());

        assertTrue(new PlayerProgress(sameAsHome, HOME, cards()).hasWon());
    }

    @Test
    @DisplayName("FA-33: Without cards a player away from the own home corner has not won")
    void playerWithoutCardsHasNotWonAwayFromHome() {
        assertFalse(new PlayerProgress(EMPTY_FIELD, HOME, cards()).hasWon());
        // The home corner of another player does not count.
        assertFalse(new PlayerProgress(OTHER_CORNER, HOME, cards()).hasWon());
    }

    // -------------------------------------------------------------- validation

    @Test
    @DisplayName("FA-13: Null constructor arguments are rejected")
    void nullConstructorArgumentsAreRejected() {
        TreasureCards cards = cards(FIRST);

        assertThrows(IllegalArgumentException.class, () -> new PlayerProgress(null, HOME, cards));
        assertThrows(IllegalArgumentException.class, () -> new PlayerProgress(HOME, null, cards));
        assertThrows(IllegalArgumentException.class, () -> new PlayerProgress(HOME, HOME, null));
    }

    @Test
    @DisplayName("FA-13: moveTo rejects a null target and a null board")
    void moveToRejectsNull() {
        Board board = treasureBoard();
        PlayerProgress withCards = atHome(FIRST);
        PlayerProgress withoutCards = atHome();

        assertThrows(IllegalArgumentException.class, () -> withCards.moveTo(null, board));
        assertThrows(IllegalArgumentException.class, () -> withCards.moveTo(FIRST_FIELD, null));
        // Without cards there is nothing to look up on the board, but the check still applies.
        assertThrows(IllegalArgumentException.class, () -> withoutCards.moveTo(null, board));
        assertThrows(IllegalArgumentException.class, () -> withoutCards.moveTo(HOME, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("positionsOutside5x7")
    @DisplayName("FA-13: moveTo rejects a target outside the board")
    void moveToRejectsTargetOutsideBoard(Position outside) {
        Board board = Board.of(grid(5, 7), plainTile());
        PlayerProgress withCards = atHome(FIRST);
        PlayerProgress withoutCards = atHome();

        assertThrows(IllegalArgumentException.class, () -> withCards.moveTo(outside, board));
        assertThrows(IllegalArgumentException.class, () -> withoutCards.moveTo(outside, board));
    }

    @Test
    @DisplayName("FA-13: The last field of a non-square board is a valid target")
    void lastFieldOfNonSquareBoardIsValidTarget() {
        Board board = Board.of(grid(5, 7), plainTile());
        Position lastField = new Position(4, 6);

        assertEquals(lastField, atHome(FIRST).moveTo(lastField, board).progress().position());
    }

    private static Stream<Position> positionsOutside5x7() {
        return Stream.of(
                new Position(5, 0),   // first row below the board
                new Position(0, 7),   // first column right of the board
                new Position(6, 4));  // would be inside if rows and columns were swapped
    }

    // ----------------------------------------------------------------- helpers

    /** Moves a player with the cards FIRST, SECOND, THIRD and expects no change of the cards. */
    private static void assertNothingCollected(Position target) {
        PlayerProgress.MoveResult result =
                atHome(FIRST, SECOND, THIRD).moveTo(target, treasureBoard());

        assertEquals(Optional.empty(), result.collected());
        assertProgress(target, List.of(FIRST, SECOND, THIRD), result.progress());
    }

    /** The home corner never changes, so it is checked every time. */
    private static void assertProgress(Position position, List<Treasure> cards,
                                       PlayerProgress actual) {
        assertEquals(position, actual.position());
        assertEquals(HOME, actual.home());
        assertEquals(cards, actual.cards().asList());
    }

    private static PlayerProgress atHome(Treasure... treasures) {
        return new PlayerProgress(HOME, HOME, cards(treasures));
    }

    private static TreasureCards cards(Treasure... treasures) {
        return TreasureCards.of(List.of(treasures));
    }

    private static Board treasureBoard() {
        List<List<Tile>> tiles = grid(BOARD_SIZE, BOARD_SIZE);
        place(tiles, FIRST_FIELD, tile(FIRST, null));
        place(tiles, SECOND_FIELD, tile(SECOND, null));
        place(tiles, THIRD_FIELD, tile(THIRD, null));
        place(tiles, FOREIGN_FIELD, tile(FOREIGN, null));
        place(tiles, BONUS_FIELD, tile(null, new Bonus(BonusType.SWAP)));
        return Board.of(tiles, plainTile());
    }

    private static void place(List<List<Tile>> tiles, Position position, Tile tile) {
        tiles.get(position.row()).set(position.column(), tile);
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

    private static Tile tile(Treasure treasure, Bonus bonus) {
        return new Tile(List.of(Direction.UP, Direction.DOWN),
                Rotation.ROTATION_0, treasure, bonus, false);
    }
}
