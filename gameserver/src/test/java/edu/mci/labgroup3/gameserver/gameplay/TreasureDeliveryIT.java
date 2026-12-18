package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.util.List;

class TreasureDeliveryIT {
    @Test
    @org.junit.jupiter.api.DisplayName("FA-10, FA-13, SA-04: start and reconnect are private")
    void startAndReconnectArePrivate() {
        var f = new Fixtures();
        f.treasures.start();
        assertEquals(1, f.a.inbox.size());
        assertEquals(1, f.b.inbox.size());
        assertFalse(f.a.inbox.getFirst().contains("PRIVATE_CARD_B"));
        assertFalse(f.b.inbox.getFirst().contains("PRIVATE_CARD_B"));
        assertTrue(f.b.inbox.getFirst().contains("\"treasureId\":23"));
        f.treasures.reconnect("a");
        assertEquals(2, f.a.inbox.size());
        assertEquals(1, f.b.inbox.size());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-10, FA-13, SA-04: matching destination broadcasts found before private next")
    void matchingDestinationBroadcastsFoundBeforePrivateNext() throws Exception {
        var f =
                new Fixtures(
                        new Treasure(1, "Krone"),
                        List.of(new Treasure(1, "Krone"), new Treasure(2, "Ring")));
        f.game.player("a").position = new Position(1, 1);
        assertTrue(f.treasures.collectAtDestination("a"));
        assertEquals(2, f.a.inbox.size());
        assertEquals(1, f.b.inbox.size());
        assertTrue(f.a.inbox.getFirst().contains("TREASURE_FOUND"));
        var next = new ObjectMapper().readTree(f.a.inbox.get(1)).path("data");
        assertEquals(2, next.path("treasureId").asInt());
        assertEquals(1, next.path("remainingTreasureCount").asInt());
        assertEquals(10, f.game.player("a").treasurePoints);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-10, FA-13, SA-04: final card uses explicit null and no home treasure id")
    void finalCardUsesExplicitNullAndNoHomeTreasureId() throws Exception {
        var f = new Fixtures(new Treasure(1, "Krone"), List.of(new Treasure(1, "Krone")));
        f.game.player("a").position = new Position(1, 1);
        f.treasures.collectAtDestination("a");
        var data = new ObjectMapper().readTree(f.a.inbox.getLast()).path("data");
        assertTrue(data.has("treasureId"));
        assertTrue(data.path("treasureId").isNull());
        assertFalse(data.has("name"));
        assertEquals(0, data.path("remainingTreasureCount").asInt());
        assertFalse(f.treasures.collectAtDestination("a"));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-10, FA-13, SA-04: wrong treasure does not consume card")
    void wrongTreasureDoesNotConsumeCard() {
        var f = new Fixtures(new Treasure(2, "Ring"), List.of(new Treasure(1, "Krone")));
        f.game.player("a").position = new Position(1, 1);
        assertFalse(f.treasures.collectAtDestination("a"));
        assertEquals(1, f.game.player("a").cards.size());
        assertTrue(f.a.inbox.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-10, FA-13, SA-04: passing does not collect at destination")
    void passingDoesNotCollectAtDestination() {
        var f = new Fixtures(new Treasure(1, "Krone"), List.of(new Treasure(1, "Krone")));
        f.movePhase();
        f.game.player("a").position = new Position(1, 1);
        f.flow.pass("a");
        assertEquals(1, f.game.player("a").cards.size());
    }
}
