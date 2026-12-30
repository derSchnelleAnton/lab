package edu.mci.labgroup3.gameserver.gameplay;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import edu.mci.labgroup3.common.domain.sprint1.Model.Game;
import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.NextTreasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TreasureFound;
import edu.mci.labgroup3.gameserver.gameplay.Messages.Bus;
import edu.mci.labgroup3.gameserver.gameplay.Messages.Envelope;

/**
 * Hands out treasure cards and collects treasures.
 * Implements FA-10, FA-13 and SA-04: a card is only ever sent to its owner.
 */
@Slf4j
@RequiredArgsConstructor
public final class Treasures {

    private final Game game;
    private final Bus bus;
    private final int pointsPerTreasure;

    /** Sends every player their own first treasure card. */
    public void start() {
        game.players.keySet().forEach(this::sendCurrentCard);
    }

    /**
     * Sends a reconnected player their current treasure card again.
     *
     * @param playerId id of the reconnected player
     */
    public void reconnect(String playerId) {
        sendCurrentCard(playerId);
    }

    /**
     * Collects the treasure on the player's field if it matches their current card.
     *
     * @param playerId id of the player who reached the field
     * @return true if a treasure was collected
     */
    public boolean collectAtDestination(String playerId) {
        Player player = game.player(playerId);
        Treasure treasure = game.board.tile(player.position).treasure();
        if (treasure == null || player.cards.isEmpty() || player.cards.getFirst().id() != treasure.id()) {
            return false;
        }
        player.cards.removeFirst();
        player.collected++;
        player.treasurePoints += pointsPerTreasure;
        log.info("Treasure collected: player={}, treasure={}", playerId, treasure.id());
        bus.broadcast(new Envelope(TreasureFound.TYPE,
                new Found(playerId, treasure.id(), treasure.name(), pointsPerTreasure)));
        sendCurrentCard(playerId);
        return true;
    }

    private void sendCurrentCard(String playerId) {
        Player player = game.player(playerId);
        Next next = player.cards.isEmpty()
                ? new Next(null, null, 0)
                : new Next(player.cards.getFirst().id(), player.cards.getFirst().name(), player.cards.size());
        bus.send(playerId, new Envelope(NextTreasure.TYPE, next));
    }

    /**
     * Payload of TREASURE_FOUND.
     *
     * @param playerId      player who found the treasure
     * @param treasureId    common treasure id
     * @param treasureName  name for server-side use, not part of the JSON
     * @param pointsAwarded points for this treasure
     */
    public record Found(String playerId, int treasureId, String treasureName, int pointsAwarded) {
    }

    /**
     * Payload of NEXT_TREASURE.
     *
     * @param treasureId             common treasure id or null if all treasures are collected
     * @param name                   name for server-side use, not part of the JSON
     * @param remainingTreasureCount number of cards still to be collected including this one
     */
    public record Next(Integer treasureId, String name, int remainingTreasureCount) {
    }
}
