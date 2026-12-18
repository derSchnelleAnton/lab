package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.RuleError;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.TurnState;

import org.junit.jupiter.api.Test;

class TurnCycleIT {
    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: full cycle updates clients and changes player")
    void fullCycleUpdatesClientsAndChangesPlayer() {
        var f = new Fixtures();
        var deadline = f.game.deadline;
        f.movePhase();
        assertEquals(TurnState.WAITING_FOR_MOVE, f.game.phase);
        assertEquals(deadline, f.game.deadline);
        assertFalse(f.messages.snapshot().currentTurnInfo().reachablePositions().isEmpty());
        f.flow.move("a", new Position(0, 1));
        assertEquals("b", f.game.active);
        assertEquals(TurnState.WAITING_FOR_BONUS_USE, f.game.phase);
        assertEquals(3, f.a.inbox.size());
        assertEquals(f.a.inbox, f.b.inbox);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: wrong actor and phase never mutate board")
    void wrongActorAndPhaseNeverMutateBoard() {
        var f = new Fixtures();
        var before = f.game.board.snapshot();
        var p = new Push(1, 0, 0, Direction.RIGHT);
        assertEquals(
                ErrorCode.NOT_YOUR_TURN,
                assertThrows(RuleError.class, () -> f.flow.push("b", p)).code);
        assertEquals(
                ErrorCode.INVALID_TURN_PHASE,
                assertThrows(RuleError.class, () -> f.flow.push("a", p)).code);
        assertEquals(before, f.game.board.snapshot());
        assertTrue(f.a.inbox.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: pass keeps position and changes player")
    void passKeepsPositionAndChangesPlayer() {
        var f = new Fixtures();
        f.movePhase();
        var before = f.game.player("a").position;
        f.flow.pass("a");
        assertEquals(before, f.game.player("a").position);
        assertEquals("b", f.game.active);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: second push needs success before movement")
    void secondPushNeedsSuccessBeforeMovement() {
        var f = new Fixtures();
        f.game.phase = TurnState.WAITING_FOR_PUSH;
        f.game.activeBonus = BonusType.PUSH_TWICE;
        f.game.remainingPushes = 2;
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        assertEquals(TurnState.WAITING_FOR_PUSH, f.game.phase);
        assertThrows(RuleError.class, () -> f.flow.push("a", new Push(1, 2, 0, Direction.LEFT)));
        assertEquals(1, f.game.remainingPushes);
        f.flow.push("a", new Push(0, 1, 0, Direction.DOWN));
        assertEquals(TurnState.WAITING_FOR_MOVE, f.game.phase);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: command error is unicast only")
    void commandErrorIsUnicastOnly() {
        var f = new Fixtures();
        f.flow.command(
                "b", "PUSH_TILE", () -> f.flow.push("b", new Push(1, 0, 0, Direction.RIGHT)));
        assertTrue(f.a.inbox.isEmpty());
        assertEquals(1, f.b.inbox.size());
        assertTrue(f.b.inbox.getFirst().contains("NOT_YOUR_TURN"));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11: late command cannot act in next turn")
    void lateCommandCannotActInNextTurn() {
        var f = new Fixtures();
        f.clock.now = f.game.deadline;
        f.flow.pass("a");
        assertEquals("b", f.game.active);
        assertEquals(TurnState.WAITING_FOR_BONUS_USE, f.game.phase);
    }
}
