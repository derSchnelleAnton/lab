package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GameTimeLimitIT {
    @Test
    @DisplayName("FA-14: overall game deadline is not triggered before the exact limit")
    void ignoresEarlyCallback() {
        var fixture = new Fixtures();

        assertFalse(fixture.flow.gameTimeout());
        assertFalse(fixture.game.ended);
        assertTrue(fixture.a.inbox.isEmpty());
    }

    @Test
    @DisplayName("FA-14, FA-15: overall timeout ends once and ranks all players by score")
    void endsAtDeadlineWithScoreRanking() {
        var fixture = new Fixtures();
        fixture.game.player("b").achievementPoints = 20;
        fixture.clock.now = fixture.game.endTime;

        assertTrue(fixture.flow.gameTimeout());
        assertFalse(fixture.flow.gameTimeout());
        var result = ProtocolMessages.mapper().readTree(fixture.a.inbox.getLast()).path("data");

        assertTrue(fixture.game.ended);
        assertEquals(1, fixture.a.inbox.size());
        assertEquals("TIME_UP", result.path("reason").asText());
        assertEquals("b", result.path("winnerPlayerId").asText());
        assertEquals(2, result.path("ranking").size());
    }

    @Test
    @DisplayName("FA-14: a command arriving at the overall deadline cannot start a new turn")
    void rejectsLateCommandWithoutAdvancingTurn() {
        var fixture = new Fixtures();
        var turnId = fixture.game.turnId;
        fixture.clock.now = fixture.game.endTime;

        fixture.flow.pass("a");

        assertTrue(fixture.game.ended);
        assertEquals(turnId, fixture.game.turnId);
    }
}
