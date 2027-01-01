package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

class ProtocolMessagesTest {
    @Test
    @DisplayName("FA-09: full-state mapping reuses the common GameStateUpdate type")
    void mapsSnapshotToExistingCommonType() {
        var fixture = new Fixtures();

        var message =
                ProtocolMessages.convert(
                        new Messages.Envelope("GAME_STATE_UPDATE", fixture.messages.snapshot()));

        assertInstanceOf(GameStateUpdate.class, message);
    }

    @Test
    @DisplayName("FA-09: version 4 board treasure contains an ID and no name")
    void omitsTreasureNamesFromBoard() {
        var fixture =
                new Fixtures(
                        new Treasure(1, "PRIVATE_NAME"), List.of(new Treasure(1, "PRIVATE_NAME")));

        fixture.messages.broadcast();
        var treasure =
                ProtocolMessages.mapper()
                        .readTree(fixture.a.inbox.getFirst())
                        .path("data")
                        .path("board")
                        .path("tiles")
                        .get(1)
                        .get(1)
                        .path("treasure");

        assertEquals(1, treasure.path("id").asInt());
        assertFalse(treasure.has("name"));
    }

    @Test
    @DisplayName("FA-13: version 4 treasure-found contains no legacy treasureName field")
    void omitsTreasureNamesFromFoundEvent() {
        var event =
                new Messages.Envelope(
                        "TREASURE_FOUND", new Treasures.Found("a", 4, "PRIVATE_NAME", 10));

        var data =
                ProtocolMessages.mapper()
                        .readTree(
                                new Messages.Bus(
                                                (session, error) -> {
                                                    throw new AssertionError(error);
                                                })
                                        .json(event))
                        .path("data");

        assertEquals(4, data.path("treasureId").asInt());
        assertFalse(data.has("treasureName"));
    }

    @Test
    @DisplayName("FA-10: version 4 empty treasure card preserves explicit null ID")
    void preservesNullTreasureId() {
        var event = new Messages.Envelope("NEXT_TREASURE", new Treasures.Next(null, null, 0));

        var data =
                ProtocolMessages.mapper()
                        .readTree(
                                new Messages.Bus(
                                                (session, error) -> {
                                                    throw new AssertionError(error);
                                                })
                                        .json(event))
                        .path("data");

        assertTrue(data.has("treasureId"));
        assertTrue(data.path("treasureId").isNull());
        assertFalse(data.has("name"));
        assertEquals(0, data.path("remainingTreasureCount").asInt());
    }

    @Test
    @DisplayName("FA-11.1: PUSH_FIXED sends flat insertion coordinates in details")
    void fixedPushHasFlatDetails() {
        var insertion =
                new edu.mci.labgroup3.common.domain.sprint1.Model.Push(
                        2, 0, 1, edu.mci.labgroup3.common.model.Direction.RIGHT);
        var event =
                new Messages.Envelope(
                        "BONUS_USED",
                        new Messages.BonusEffect(
                                "a",
                                edu.mci.labgroup3.common.model.BonusType.PUSH_FIXED,
                                insertion));

        var data =
                ProtocolMessages.mapper()
                        .readTree(
                                new Messages.Bus(
                                                (session, error) -> {
                                                    throw new AssertionError(error);
                                                })
                                        .json(event))
                        .path("data")
                        .path("details");

        assertEquals(2, data.path("rowIndex").asInt());
        assertEquals(0, data.path("columnIndex").asInt());
        assertEquals(1, data.path("rotation").asInt());
        assertEquals("RIGHT", data.path("direction").asText());
        assertFalse(data.has("push"));
    }
}
