package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BoardModelTest {

    private static final InsertPosition ROW_1_FROM_LEFT =
            new InsertPosition(new Coordinates(1, 0), Direction.RIGHT);
    private static final InsertPosition ROW_1_FROM_RIGHT =
            new InsertPosition(new Coordinates(1, 2), Direction.LEFT);

    // ---------- Allowed actions ----------

    @ParameterizedTest(name = "own turn: {0}, {1}")
    @CsvSource({
            "true,  WAITING_FOR_BONUS_USE, false, false, true",
            "true,  WAITING_FOR_PUSH,      true,  false, false",
            "true,  WAITING_FOR_MOVE,      false, true,  true",
            "false, WAITING_FOR_BONUS_USE, false, false, false",
            "false, WAITING_FOR_PUSH,      false, false, false",
            "false, WAITING_FOR_MOVE,      false, false, false"})
    @DisplayName("allows actions only in the own turn and in the matching phase")
    void allowedActions_dependOnTurnAndPhase(
            boolean ownTurn, TurnState turnState, boolean canPush, boolean canMove, boolean canPass) {
        BoardModel board = board(ownTurn, turnState, null);

        assertThat(board.canPush()).isEqualTo(canPush);
        assertThat(board.canMove()).isEqualTo(canMove);
        assertThat(board.canPass()).isEqualTo(canPass);
    }

    @Test
    @DisplayName("does not allow to reverse the last push")
    void canPushAt_reverseOfLastPush_isNotAllowed() {
        BoardModel board = board(true, TurnState.WAITING_FOR_PUSH, ROW_1_FROM_LEFT);

        assertThat(board.canPushAt(ROW_1_FROM_RIGHT)).isFalse();
        assertThat(board.canPushAt(ROW_1_FROM_LEFT)).isTrue();
    }

    @Test
    @DisplayName("allows every position before the first push")
    void canPushAt_withoutLastPush_isAllowed() {
        BoardModel board = board(true, TurnState.WAITING_FOR_PUSH, null);

        assertThat(board.canPushAt(ROW_1_FROM_RIGHT)).isTrue();
    }

    // ---------- Move targets ----------

    @ParameterizedTest(name = "own turn: {0}, target column {1}")
    @CsvSource({
            "true,  1, true",
            "true,  2, false",
            "true,  3, false",
            "false, 1, false"})
    @DisplayName("allows only free reachable positions in the own turn")
    void canMoveTo_dependsOnReachabilityAndOtherPawns(boolean ownTurn, int column, boolean expected) {
        // column 1: reachable and free, column 2: occupied by Bob, column 3: not reachable
        PlayerModel alice = pawn("p-101", 0, true, ownTurn);
        PlayerModel bob = pawn("p-102", 2, false, !ownTurn);
        Set<Coordinates> reachable = Set.of(new Coordinates(0, 1), new Coordinates(0, 2));
        BoardModel board = new BoardModel(0, 0, List.of(), null, List.of(alice, bob),
                reachable, TurnState.WAITING_FOR_MOVE, null);

        assertThat(board.canMoveTo(new Coordinates(0, column))).isEqualTo(expected);
    }

    // ---------- private helper methods ----------

    private static BoardModel board(boolean ownTurn, TurnState turnState, InsertPosition lastPush) {
        Coordinates start = new Coordinates(0, 0);
        PlayerModel activePlayer = new PlayerModel("p-101", "Alice", PawnStyle.RED,
                start, start, 6, true, ownTurn, true, false, false);
        return new BoardModel(0, 0, List.of(), null, List.of(activePlayer), Set.of(), turnState, lastPush);
    }

    private static PlayerModel pawn(String playerId, int column, boolean active, boolean own) {
        Coordinates position = new Coordinates(0, column);
        return new PlayerModel(playerId, playerId, PawnStyle.RED,
                position, position, 6, active, own, true, false, false);
    }
}