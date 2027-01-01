package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.model.Direction;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class GameEndingIT {
    @Test
    @org.junit.jupiter.api.DisplayName("FA-14, FA-15: needs both no cards and home")
    void needsBothNoCardsAndHome() {
        var f = new Fixtures();
        assertFalse(f.ending.checkHome("a"));
        f.game.player("a").cards.clear();
        f.game.player("a").position = new Position(1, 1);
        assertFalse(f.ending.checkHome("a"));
        assertFalse(f.game.ended);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-14, FA-15: winner ranks first even when opponent has more points")
    void winnerRanksFirstEvenWhenOpponentHasMorePoints() throws Exception {
        var f = new Fixtures();
        f.game.player("a").cards.clear();
        f.game.player("b").achievementPoints = 999;
        assertTrue(f.ending.checkHome("a"));
        assertEquals(f.a.inbox, f.b.inbox);
        var data = new ObjectMapper().readTree(f.a.inbox.getFirst()).path("data");
        assertEquals("HOME_REACHED_ALL_TREASURES", data.path("reason").asText());
        assertEquals("a", data.path("winnerPlayerId").asText());
        var first = data.path("ranking").get(0);
        assertEquals("a", first.path("playerId").asText());
        assertEquals(1, first.path("rank").asInt());
        assertTrue(first.path("stats").has("blockedPaths"));
        assertTrue(first.path("scoreBreakdown").has("treasurePoints"));
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-14, FA-15: ending is idempotent and rejects future actions")
    void endingIsIdempotentAndRejectsFutureActions() {
        var f = new Fixtures();
        f.game.player("a").cards.clear();
        f.ending.checkHome("a");
        assertFalse(f.ending.checkHome("a"));
        assertEquals(1, f.a.inbox.size());
        assertThrows(IllegalStateException.class, () -> f.flow.pass("a"));
        assertThrows(IllegalStateException.class, () -> f.flow.move("a", new Position(0, 1)));
        assertThrows(
                IllegalStateException.class,
                () -> f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT)));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-14, FA-15: departed players stay in ranking")
    void departedPlayersStayInRanking() throws Exception {
        var f = new Fixtures();
        var b = f.game.player("b");
        b.left = true;
        b.connected = false;
        b.position = null;
        f.game.player("a").cards.clear();
        f.ending.checkHome("a");
        var ranking =
                new ObjectMapper().readTree(f.a.inbox.getFirst()).path("data").path("ranking");
        assertEquals(2, ranking.size());
        assertTrue(ranking.get(1).path("hasLeft").asBoolean());
        assertFalse(ranking.get(1).path("isConnected").asBoolean());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-14, FA-15: home movement ends before starting another turn")
    void homeMovementEndsBeforeStartingAnotherTurn() {
        var f = new Fixtures();
        f.game.player("a").cards.clear();
        f.movePhase();
        f.game.player("a").position = new Position(0, 1);
        f.flow.move("a", new Position(0, 0));
        assertTrue(f.game.ended);
        assertEquals("a", f.game.active);
        assertTrue(f.a.inbox.getLast().contains("GAME_OVER"));
    }
}
