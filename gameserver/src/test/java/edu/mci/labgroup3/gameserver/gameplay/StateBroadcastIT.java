package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.model.BonusType;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class StateBroadcastIT {
    @org.junit.jupiter.api.Timeout(2)
    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-28, SA-04: full state has no private cards or tokens")
    void fullStateHasNoPrivateCardsOrTokens() throws Exception {
        var f = new Fixtures();
        f.messages.broadcast();
        var json = new ObjectMapper().readTree(f.a.inbox.getFirst());
        assertEquals("GAME_STATE_UPDATE", json.path("type").asText());
        var data = json.path("data");
        assertTrue(data.has("board"));
        assertTrue(data.has("players"));
        assertTrue(data.has("currentTurnInfo"));
        assertEquals(3, data.path("board").path("tiles").size());
        assertFalse(data.path("board").has("lastPush"));
        assertFalse(f.a.inbox.getFirst().contains("PRIVATE_CARD_B"));
        assertFalse(f.a.inbox.getFirst().contains("SECRET_TOKEN"));
        assertEquals(2, data.path("players").size());
        assertTrue(data.path("currentTurnInfo").has("activeBonus"));
        assertTrue(data.path("currentTurnInfo").path("activeBonus").isNull());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-09, FA-28, SA-04: reconnect only receives own unicast")
    void reconnectOnlyReceivesOwnUnicast() {
        var f = new Fixtures();
        f.messages.reconnect("a");
        assertEquals(1, f.a.inbox.size());
        assertTrue(f.b.inbox.isEmpty());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-28, SA-04: post push contains last push and snapshot is immutable")
    void postPushContainsLastPushAndSnapshotIsImmutable() {
        var f = new Fixtures();
        var before = f.messages.snapshot();
        f.movePhase();
        assertNotNull(f.messages.snapshot().board().lastPush());
        assertNull(before.board().lastPush());
        assertThrows(UnsupportedOperationException.class, () -> before.board().tiles().clear());
        assertThrows(UnsupportedOperationException.class, () -> before.players().clear());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-28, SA-04: broken client does not prevent delivery to others")
    void brokenClientDoesNotPreventDeliveryToOthers() {
        var f = new Fixtures();
        f.a.fail = true;
        f.messages.broadcast();
        assertEquals(1, f.b.inbox.size());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-28, SA-04: replacing session does not leak to old connection")
    void replacingSessionDoesNotLeakToOldConnection() {
        var f = new Fixtures();
        var replacement = new Fixtures.Session("a");
        f.bus.add(replacement);
        f.messages.reconnect("a");
        assertTrue(f.a.inbox.isEmpty());
        assertEquals(1, replacement.inbox.size());
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-09, FA-28, SA-04: movement bonus has no regular reachable positions")
    void movementBonusHasNoRegularReachablePositions() {
        var f = new Fixtures();
        f.movePhase();
        f.game.activeBonus = BonusType.BEAM;
        assertTrue(f.messages.snapshot().currentTurnInfo().reachablePositions().isEmpty());
    }
}
