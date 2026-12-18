package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.util.List;

class JourneyIT {
    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11, FA-13, FA-14: activation push treasure private next opponent turn and"
                    + " homecoming")
    void activationPushTreasurePrivateNextOpponentTurnAndHomecoming() throws Exception {
        var f = new Fixtures(new Treasure(1, "Krone"), List.of(new Treasure(1, "Krone")));
        f.game.player("a").bonuses.add(BonusType.BEAM);
        f.treasures.start();
        f.flow.activate("a", BonusType.BEAM);
        f.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        f.flow.beam("a", new Position(1, 2));
        assertEquals(0, f.game.player("a").cards.size());
        assertEquals(1, f.game.player("a").collected);
        assertEquals("b", f.game.active);
        assertFalse(f.game.ended);
        f.flow.pass("b");
        f.flow.push("b", new Push(1, 0, 0, Direction.RIGHT));
        f.flow.pass("b");
        assertEquals("a", f.game.active);
        f.flow.pass("a");
        f.flow.push("a", new Push(0, 1, 0, Direction.DOWN));
        f.flow.move("a", new Position(0, 0));
        assertTrue(f.game.ended);
        assertEquals("a", f.game.active);
        var mapper = new ObjectMapper();
        assertEquals("GAME_OVER", mapper.readTree(f.a.inbox.getLast()).path("type").asText());
        assertEquals(
                "GAME_STATE_UPDATE",
                mapper.readTree(f.a.inbox.get(f.a.inbox.size() - 2)).path("type").asText());
        long nextForB = f.b.inbox.stream().filter(s -> s.contains("NEXT_TREASURE")).count();
        assertEquals(1, nextForB);
        for (var line : f.a.inbox) {
            var event = mapper.readTree(line);
            if (event.path("type").asText().equals("GAME_STATE_UPDATE")) {
                assertFalse(line.contains("PRIVATE_CARD_B"));
                assertFalse(line.contains("SECRET_TOKEN"));
            }
        }
    }
}
