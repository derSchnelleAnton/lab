package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.RuleError;
import edu.mci.labgroup3.common.domain.sprint1.Model.Tile;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.TurnState;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.util.EnumSet;
import java.util.List;

class TurnPhasesTest {
    private static Fixtures withBonus(BonusType bonus) {
        var f = new Fixtures();
        f.game.player("a").bonuses.add(bonus);
        return f;
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: new turn starts with bonus phase and one push")
    void newTurnStartsWithBonusPhaseAndOnePush() {
        var f = new Fixtures();
        assertEquals(TurnState.WAITING_FOR_BONUS_USE, f.game.phase);
        assertEquals(1, f.game.remainingPushes);
        assertNull(f.game.activeBonus);
        assertTrue(f.game.turnId > 0);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: activation consumes exactly one bonus")
    void activationConsumesExactlyOneBonus() {
        var f = withBonus(BonusType.BEAM);
        f.flow.activate("a", BonusType.BEAM);
        assertTrue(f.game.player("a").bonuses.isEmpty());
        assertEquals(BonusType.BEAM, f.game.activeBonus);
        assertEquals(TurnState.WAITING_FOR_PUSH, f.game.phase);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: missing bonus cannot change turn")
    void missingBonusCannotChangeTurn() {
        var f = new Fixtures();
        var before = f.messages.snapshot();
        assertEquals(
                ErrorCode.BONUS_NOT_AVAILABLE,
                assertThrows(RuleError.class, () -> f.flow.activate("a", BonusType.BEAM)).code);
        assertEquals(before, f.messages.snapshot());
        assertTrue(f.a.inbox.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: second activation cannot consume another bonus")
    void secondActivationCannotConsumeAnotherBonus() {
        var f = withBonus(BonusType.BEAM);
        f.game.player("a").bonuses.add(BonusType.SWAP);
        f.flow.activate("a", BonusType.BEAM);
        assertEquals(
                ErrorCode.INVALID_TURN_PHASE,
                assertThrows(RuleError.class, () -> f.flow.activate("a", BonusType.SWAP)).code);
        assertEquals(List.of(BonusType.SWAP), f.game.player("a").bonuses);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: another player cannot activate bonus")
    void anotherPlayerCannotActivateBonus() {
        var f = withBonus(BonusType.BEAM);
        var before = f.messages.snapshot();
        assertEquals(
                ErrorCode.NOT_YOUR_TURN,
                assertThrows(RuleError.class, () -> f.flow.activate("b", BonusType.BEAM)).code);
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: pass in push phase does not change deadline")
    void passInPushPhaseDoesNotChangeDeadline() {
        var f = new Fixtures();
        f.flow.pass("a");
        var before = f.messages.snapshot();
        assertThrows(RuleError.class, () -> f.flow.pass("a"));
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: activation and push keep same deadline")
    void activationAndPushKeepSameDeadline() {
        var f = withBonus(BonusType.BEAM);
        var deadline = f.game.deadline;
        f.clock.now = f.clock.now.plusSeconds(5);
        f.flow.activate("a", BonusType.BEAM);
        f.clock.now = f.clock.now.plusSeconds(5);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        assertEquals(deadline, f.game.deadline);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: double push completes bonus only after second push")
    void doublePushCompletesBonusOnlyAfterSecondPush() throws Exception {
        var f = withBonus(BonusType.PUSH_TWICE);
        f.flow.activate("a", BonusType.PUSH_TWICE);
        assertEquals(2, f.game.remainingPushes);
        f.a.inbox.clear();
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        assertTrue(f.a.inbox.stream().noneMatch(s -> s.contains("BONUS_USED")));
        f.flow.push("a", new Push(0, 1, 1, Direction.DOWN));
        assertEquals(TurnState.WAITING_FOR_MOVE, f.game.phase);
        var event =
                f.a.inbox.stream().filter(s -> s.contains("BONUS_USED")).findFirst().orElseThrow();
        assertEquals(
                2,
                new ObjectMapper()
                        .readTree(event)
                        .path("data")
                        .path("details")
                        .path("pushes")
                        .size());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: invalid second push keeps first and does not reconsume bonus")
    void invalidSecondPushKeepsFirstAndDoesNotReconsumeBonus() {
        var f = withBonus(BonusType.PUSH_TWICE);
        f.flow.activate("a", BonusType.PUSH_TWICE);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        var before = f.messages.snapshot();
        assertThrows(RuleError.class, () -> f.flow.push("a", new Push(1, 2, 2, Direction.LEFT)));
        assertEquals(before, f.messages.snapshot());
        assertEquals(1, f.game.player("a").pushes);
        assertTrue(f.game.player("a").bonuses.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: beam needs correct phase and bonus")
    void beamNeedsCorrectPhaseAndBonus() {
        var f = withBonus(BonusType.BEAM);
        assertThrows(RuleError.class, () -> f.flow.beam("a", new Position(1, 1)));
        f.flow.activate("a", BonusType.BEAM);
        assertThrows(RuleError.class, () -> f.flow.beam("a", new Position(1, 1)));
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: beam replaces regular move and does not count walking steps")
    void beamReplacesRegularMoveAndDoesNotCountWalkingSteps() {
        var f = withBonus(BonusType.BEAM);
        f.flow.activate("a", BonusType.BEAM);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        assertEquals(
                ErrorCode.INVALID_TURN_PHASE,
                assertThrows(RuleError.class, () -> f.flow.move("a", new Position(1, 1))).code);
        f.flow.beam("a", new Position(1, 1));
        assertEquals(new Position(1, 1), f.game.player("a").position);
        assertEquals(0, f.game.player("a").steps);
        assertEquals("b", f.game.active);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: invalid beam leaves consumed bonus and turn state untouched")
    void invalidBeamLeavesConsumedBonusAndTurnStateUntouched() {
        var f = withBonus(BonusType.BEAM);
        f.flow.activate("a", BonusType.BEAM);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        var before = f.messages.snapshot();
        assertEquals(
                ErrorCode.INVALID_BONUS_TARGET,
                assertThrows(RuleError.class, () -> f.flow.beam("a", f.game.player("b").position))
                        .code);
        assertThrows(RuleError.class, () -> f.flow.beam("a", new Position(20, 20)));
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: swap replaces movement and preserves other player progress")
    void swapReplacesMovementAndPreservesOtherPlayerProgress() {
        var f = withBonus(BonusType.SWAP);
        f.flow.activate("a", BonusType.SWAP);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        var a = f.game.player("a").position;
        var b = f.game.player("b").position;
        int cards = f.game.player("b").cards.size();
        f.flow.swap("a", "b");
        assertEquals(b, f.game.player("a").position);
        assertEquals(a, f.game.player("b").position);
        assertEquals(cards, f.game.player("b").cards.size());
        assertEquals("b", f.game.active);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: self unknown and departed swap targets rejected")
    void selfUnknownAndDepartedSwapTargetsRejected() {
        var f = withBonus(BonusType.SWAP);
        f.flow.activate("a", BonusType.SWAP);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        assertThrows(RuleError.class, () -> f.flow.swap("a", "a"));
        assertThrows(RuleError.class, () -> f.flow.swap("a", "unknown"));
        f.game.player("b").left = true;
        f.game.player("b").connected = false;
        f.game.player("b").position = null;
        assertThrows(RuleError.class, () -> f.flow.swap("a", "b"));
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: passing with movement bonus does not refund inventory")
    void passingWithMovementBonusDoesNotRefundInventory() {
        var f = withBonus(BonusType.BEAM);
        f.flow.activate("a", BonusType.BEAM);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        f.flow.pass("a");
        assertTrue(f.game.player("a").bonuses.isEmpty());
        assertNull(f.game.activeBonus);
        assertEquals("b", f.game.active);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: fixed push uses even inner line and not normal push")
    void fixedPushUsesEvenInnerLineAndNotNormalPush() {
        var f = new Fixtures(5);
        f.game.player("a").bonuses.add(BonusType.PUSH_FIXED);
        f.flow.activate("a", BonusType.PUSH_FIXED);
        assertThrows(RuleError.class, () -> f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT)));
        f.flow.fixedPush("a", new Push(2, 0, 1, Direction.RIGHT));
        assertEquals(TurnState.WAITING_FOR_MOVE, f.game.phase);
        assertEquals(0, f.game.remainingPushes);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: boundary fixed push rejected without mutation")
    void boundaryFixedPushRejectedWithoutMutation() {
        var f = new Fixtures(5);
        f.game.player("a").bonuses.add(BonusType.PUSH_FIXED);
        f.flow.activate("a", BonusType.PUSH_FIXED);
        var before = f.messages.snapshot();
        assertThrows(
                RuleError.class, () -> f.flow.fixedPush("a", new Push(0, 0, 0, Direction.RIGHT)));
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: early and stale timers are ignored")
    void earlyAndStaleTimersAreIgnored() {
        var f = new Fixtures();
        long old = f.game.turnId;
        assertFalse(f.flow.timeout(old));
        f.movePhase();
        f.flow.pass("a");
        f.clock.now = f.game.deadline;
        var before = f.messages.snapshot();
        assertFalse(f.flow.timeout(old));
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: timeout at exact deadline starts new bonus phase")
    void timeoutAtExactDeadlineStartsNewBonusPhase() {
        var f = new Fixtures();
        long old = f.game.turnId;
        f.clock.now = f.game.deadline;
        assertTrue(f.flow.timeout(old));
        assertEquals("b", f.game.active);
        assertEquals(TurnState.WAITING_FOR_BONUS_USE, f.game.phase);
        assertTrue(f.game.turnId > old);
        assertEquals(f.clock.now.plusSeconds(30), f.game.deadline);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11, FA-26: timeout in all three phases")
    void timeoutInAllThreePhases() {
        for (int phase = 0; phase < 3; phase++) {
            var f = new Fixtures();
            if (phase > 0) f.flow.pass("a");
            if (phase > 1) f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
            long id = f.game.turnId;
            f.clock.now = f.game.deadline;
            assertTrue(f.flow.timeout(id));
            assertEquals("b", f.game.active);
            assertEquals(TurnState.WAITING_FOR_BONUS_USE, f.game.phase);
        }
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: timeout keeps first double push but discards pending effect")
    void timeoutKeepsFirstDoublePushButDiscardsPendingEffect() {
        var f = withBonus(BonusType.PUSH_TWICE);
        f.flow.activate("a", BonusType.PUSH_TWICE);
        f.flow.push("a", new Push(1, 0, 1, Direction.RIGHT));
        var board = f.game.board.snapshot();
        f.clock.now = f.game.deadline;
        f.flow.timeout(f.game.turnId);
        assertEquals(board, f.game.board.snapshot());
        assertTrue(f.game.player("a").bonuses.isEmpty());
        assertNull(f.game.activeBonus);
        assertEquals(1, f.game.remainingPushes);
        assertTrue(f.game.turnPushes.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: timer after game over cannot start another turn")
    void timerAfterGameOverCannotStartAnotherTurn() {
        var f = new Fixtures();
        f.game.player("a").cards.clear();
        f.ending.checkHome("a");
        var before = f.messages.snapshot();
        f.clock.now = f.game.deadline;
        assertFalse(f.flow.timeout(f.game.turnId));
        assertEquals(before, f.messages.snapshot());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-26: rotation round trips for all masks and orientations")
    void rotationRoundTripsForAllMasksAndOrientations() {
        for (int mask = 0; mask < 16; mask++) {
            var sides = EnumSet.noneOf(Direction.class);
            for (var d : Direction.values()) if ((mask & (1 << d.ordinal())) != 0) sides.add(d);
            for (int from = 0; from < 4; from++) {
                var tile = new Tile(sides, from, null, null, false);
                for (int to = 0; to < 4; to++) assertEquals(tile, tile.orient(to).orient(from));
            }
        }
    }
}
