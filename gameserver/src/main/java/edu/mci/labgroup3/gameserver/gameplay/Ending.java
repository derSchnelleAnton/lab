package edu.mci.labgroup3.gameserver.gameplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import edu.mci.labgroup3.common.domain.sprint1.Model.Game;
import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.model.GameOverReason;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameOver;
import edu.mci.labgroup3.gameserver.gameplay.Messages.Bus;
import edu.mci.labgroup3.gameserver.gameplay.Messages.Envelope;

/** Detects the end of a game and announces the ranking. Implements FA-14 and FA-15. */
@Slf4j
@RequiredArgsConstructor
public final class Ending {

    private final Game game;
    private final Bus bus;
    /**
     * Points for returning home first. Counted as achievement points, because the score breakdown
     * of the protocol has to add up to the total and has no separate home bonus.
     */
    private final int homeBonusPoints;

    /**
     * Checks the winning condition.
     *
     * @param playerId id of the player to check
     * @return true if the player has collected all treasures and stands on their home corner
     */
    public boolean hasReachedHome(String playerId) {
        Player player = game.player(playerId);
        return player.cards.isEmpty() && player.home.equals(player.position);
    }

    /**
     * Ends the game if the player has fulfilled the winning condition.
     *
     * @param playerId id of the player to check
     * @return true if this call ended the game
     */
    public boolean checkHome(String playerId) {
        if (game.ended || !hasReachedHome(playerId)) {
            return false;
        }
        Player winner = game.player(playerId);
        winner.achievementPoints += homeBonusPoints;
        endGame(GameOverReason.HOME_REACHED_ALL_TREASURES, winner);
        return true;
    }

    /**
     * Ends the game if the game time limit is reached.
     *
     * @return true if this call ended the game
     */
    public boolean checkTimeLimit() {
        if (game.ended || game.clock.instant().isBefore(game.endTime)) {
            return false;
        }
        endGame(GameOverReason.TIME_UP, null);
        return true;
    }

    private void endGame(GameOverReason reason, Player winner) {
        game.ended = true;
        List<Entry> ranking = createRanking(winner);
        String winnerId = ranking.getFirst().playerId();
        log.info("Game over: reason={}, winner={}", reason, winnerId);
        bus.broadcast(new Envelope(GameOver.TYPE, new Result(reason, winnerId, ranking)));
    }

    /** Ranks by score; a player who reached home is first regardless of the score. Equal scores share a rank. */
    private List<Entry> createRanking(Player winner) {
        List<Player> sorted = game.players.values().stream()
                .sorted(Comparator.comparing((Player player) -> player != winner)
                        .thenComparing(Comparator.comparingInt(Ending::calculateScore).reversed()))
                .toList();
        List<Entry> ranking = new ArrayList<>();
        Player previous = null;
        for (Player player : sorted) {
            boolean isTied = previous != null && previous != winner
                    && calculateScore(previous) == calculateScore(player);
            int rank = isTied ? ranking.getLast().rank() : ranking.size() + 1;
            ranking.add(toEntry(rank, player));
            previous = player;
        }
        return List.copyOf(ranking);
    }

    private static int calculateScore(Player player) {
        return player.treasurePoints + player.achievementPoints;
    }

    private static Entry toEntry(int rank, Player player) {
        return new Entry(rank, player.id, player.username, calculateScore(player), player.steps, player.pushes,
                player.collected, player.blockedPaths, List.copyOf(player.achievements), player.connected,
                player.left, player.treasurePoints, player.achievementPoints);
    }

    /**
     * Payload of GAME_OVER.
     *
     * @param reason         why the game ended
     * @param winnerPlayerId id of the first player in the ranking
     * @param ranking        all players, best first
     */
    public record Result(GameOverReason reason, String winnerPlayerId, List<Entry> ranking) {
    }

    /**
     * One player in the ranking.
     *
     * @param rank               rank, equal for equal scores
     * @param playerId           player id
     * @param username           display name
     * @param totalScore         sum of treasure and achievement points
     * @param stepsTaken         steps walked
     * @param tilesPushed        pushes executed
     * @param treasuresCollected treasures collected
     * @param blockedPaths       paths of opponents blocked
     * @param achievements       unlocked achievements
     * @param isConnected        whether the player is connected
     * @param hasLeft            whether the player left before the end
     * @param treasurePoints     points for treasures
     * @param achievementPoints  points for achievements
     */
    public record Entry(int rank, String playerId, String username, int totalScore, int stepsTaken, int tilesPushed,
            int treasuresCollected, int blockedPaths, List<String> achievements, boolean isConnected,
            boolean hasLeft, int treasurePoints, int achievementPoints) {
    }
}
