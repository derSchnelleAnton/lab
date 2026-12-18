package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class RegressionIT {
    @Test
    @org.junit.jupiter.api.DisplayName("FA-09, FA-15: achievements survive final ranking")
    void achievementsSurviveFinalRanking() throws Exception {
        var f = new Fixtures();
        f.game.player("a").achievements.add("RUNNER");
        f.game.player("a").cards.clear();
        f.ending.checkHome("a");
        var data = new ObjectMapper().readTree(f.a.inbox.getFirst()).path("data");
        assertEquals(
                "RUNNER",
                data.path("ranking").get(0).path("stats").path("achievements").get(0).asText());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-15: failing failure handler does not block healthy client")
    void failingFailureHandlerDoesNotBlockHealthyClient() {
        var bus =
                new Messages.Bus(
                        (session, error) -> {
                            throw new IllegalStateException("error reporter unavailable");
                        });
        var broken = new Fixtures.Session("a");
        broken.fail = true;
        var healthy = new Fixtures.Session("b");
        bus.add(broken);
        bus.add(healthy);
        assertDoesNotThrow(
                () ->
                        bus.broadcast(
                                new Messages.Envelope(
                                        "ERROR",
                                        new Messages.Error(
                                                "INVALID_COMMAND", "Invalid input", "PUSH_TILE"))));
        assertEquals(1, healthy.inbox.size());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-15: final move broadcasts final board before game over")
    void finalMoveBroadcastsFinalBoardBeforeGameOver() throws Exception {
        var f = new Fixtures();
        f.game.player("a").cards.clear();
        f.movePhase();
        f.game.player("a").position = new Position(0, 1);
        f.a.inbox.clear();
        f.flow.move("a", new Position(0, 0));
        assertEquals(2, f.a.inbox.size(), "Final movement must not omit final Full-State");
        var mapper = new ObjectMapper();
        assertEquals(
                "GAME_STATE_UPDATE", mapper.readTree(f.a.inbox.getFirst()).path("type").asText());
        assertEquals("GAME_OVER", mapper.readTree(f.a.inbox.getLast()).path("type").asText());
    }
}
