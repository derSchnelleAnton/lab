package edu.mci.labgroup3.gameserver.gameplay;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import edu.mci.labgroup3.common.domain.sprint1.Model.Game;
import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.RuleError;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.gameserver.gameplay.Messages.BonusEffect;

/**
 * Enforces the turn order bonus, push, move and the time limits. Implements FA-11, FA-14 and FA-26.
 *
 * <p>All actions throw a {@link RuleError} without changing the game if they violate a rule, and an
 * {@link IllegalStateException} if the game is over. An action that arrives after the turn or the game
 * has expired is dropped; the expiry is processed instead.
 *
 * <p>Not thread-safe: commands and timer callbacks of one game must be executed one after another.
 */
@Slf4j
@RequiredArgsConstructor
public final class GameFlow {

    private final Game game;
    private final Messages messages;
    private final Treasures treasures;
    private final Ending ending;

    /**
     * Executes a client command and reports a rejection to its sender only (ERR-05).
     *
     * @param playerId id of the sender
     * @param type     protocol type of the command
     * @param action   call of the matching action of this class
     */
    public void command(String playerId, String type, Runnable action) {
        if (game.ended) {
            log.warn("Command after game over: player={}, type={}", playerId, type);
            messages.error(playerId, ErrorCode.INVALID_TURN_PHASE, "The game is over", type);
            return;
        }
        // System boundary: a faulty command must not stop the server.
        try {
            action.run();
        } catch (RuleError e) {
            log.warn("Command rejected: player={}, type={}, code={}", playerId, type, e.code);
            messages.error(playerId, e.code, e.getMessage(), type);
        } catch (RuntimeException e) {
            log.error("Command failed: player={}, type={}", playerId, type, e);
            messages.error(playerId, ErrorCode.GENERAL_ERROR, type);
        }
    }

    /**
     * Activates and consumes a bonus at the beginning of the turn.
     *
     * @param playerId id of the acting player
     * @param bonus    bonus from the player's inventory
     */
    public void activate(String playerId, BonusType bonus) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_BONUS_USE);
        if (!game.player(playerId).bonuses.remove(bonus)) {
            throw new RuleError(ErrorCode.BONUS_NOT_AVAILABLE, "The bonus is not in the inventory");
        }
        game.activeBonus = bonus;
        game.remainingPushes = bonus == BonusType.PUSH_TWICE ? 2 : 1;
        game.phase = TurnState.WAITING_FOR_PUSH;
        log.info("Bonus activated: player={}, bonus={}", playerId, bonus);
        messages.broadcast();
    }

    /**
     * Skips the bonus phase, or ends the turn without moving.
     *
     * @param playerId id of the acting player
     */
    public void pass(String playerId) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId);
        if (game.phase == TurnState.WAITING_FOR_PUSH) {
            throw new RuleError(ErrorCode.INVALID_TURN_PHASE, "The push cannot be skipped");
        }
        log.info("Passed: player={}, phase={}", playerId, game.phase);
        if (game.phase == TurnState.WAITING_FOR_BONUS_USE) {
            game.phase = TurnState.WAITING_FOR_PUSH;
        } else {
            game.advanceToNextPlayer();
        }
        messages.broadcast();
    }

    /**
     * Inserts the spare tile into an odd line.
     *
     * @param playerId id of the acting player
     * @param push     requested push
     */
    public void push(String playerId, Push push) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_PUSH);
        if (game.activeBonus == BonusType.PUSH_FIXED) {
            throw new RuleError(ErrorCode.INVALID_TURN_PHASE, "The activated bonus replaces the regular push");
        }
        executePush(playerId, push, false);
        if (game.remainingPushes == 0 && game.activeBonus == BonusType.PUSH_TWICE) {
            messages.broadcastBonusUsed(
                    new BonusEffect(playerId, BonusType.PUSH_TWICE, List.copyOf(game.turnPushes)));
        }
        messages.broadcast();
    }

    /**
     * Inserts the spare tile into an even inner line using the activated PUSH_FIXED bonus.
     *
     * @param playerId id of the acting player
     * @param push     requested push
     */
    public void fixedPush(String playerId, Push push) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_PUSH);
        requireActiveBonus(BonusType.PUSH_FIXED);
        executePush(playerId, push, true);
        messages.broadcastBonusUsed(new BonusEffect(playerId, BonusType.PUSH_FIXED, push));
        messages.broadcast();
    }

    /**
     * Moves the figure through open passages and ends the turn.
     *
     * @param playerId id of the acting player
     * @param target   destination
     */
    public void move(String playerId, Position target) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_MOVE);
        if (game.activeBonus == BonusType.BEAM || game.activeBonus == BonusType.SWAP) {
            throw new RuleError(ErrorCode.INVALID_TURN_PHASE, "The activated bonus replaces the regular move");
        }
        Player player = game.player(playerId);
        player.steps += game.board.move(player, target, game.players.values());
        log.info("Moved: player={}, target={}", playerId, target);
        finishMovement(playerId);
    }

    /**
     * Teleports the figure using the activated BEAM bonus and ends the turn.
     *
     * @param playerId id of the acting player
     * @param target   free field on the board
     */
    public void beam(String playerId, Position target) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_MOVE);
        requireActiveBonus(BonusType.BEAM);
        Player player = game.player(playerId);
        if (!game.board.isInside(target) || game.board.isOccupiedByOther(player, target, game.players.values())) {
            throw new RuleError(ErrorCode.INVALID_BONUS_TARGET, "The target must be a free field on the board");
        }
        player.position = target;
        log.info("Beamed: player={}, target={}", playerId, target);
        messages.broadcastBonusUsed(new BonusEffect(playerId, BonusType.BEAM, target));
        finishMovement(playerId);
    }

    /**
     * Swaps the figures of two players using the activated SWAP bonus and ends the turn.
     *
     * @param playerId       id of the acting player
     * @param targetPlayerId id of the player to swap with
     */
    public void swap(String playerId, String targetPlayerId) {
        if (hasExpired(playerId)) {
            return;
        }
        requireTurn(playerId, TurnState.WAITING_FOR_MOVE);
        requireActiveBonus(BonusType.SWAP);
        Player player = game.player(playerId);
        Player other = game.players.get(targetPlayerId);
        if (other == null || other == player || other.left) {
            throw new RuleError(ErrorCode.INVALID_BONUS_TARGET, "The target must be another player in the game");
        }
        Position previous = player.position;
        player.position = other.position;
        other.position = previous;
        log.info("Swapped: player={}, target={}", playerId, targetPlayerId);
        messages.broadcastBonusUsed(new BonusEffect(playerId, BonusType.SWAP, targetPlayerId));
        finishMovement(playerId);
    }

    /**
     * Handles an expired turn timer. Executed pushes remain, an activated bonus is lost.
     *
     * @param turnId turn for which the timer was started
     * @return true if the turn or the game was ended, false if the timer is early or outdated
     */
    public boolean timeout(long turnId) {
        if (gameTimeout()) {
            return true;
        }
        if (game.ended || turnId != game.turnId || game.clock.instant().isBefore(game.deadline)) {
            return false;
        }
        log.info("Turn timed out: player={}, phase={}", game.active, game.phase);
        game.advanceToNextPlayer();
        messages.broadcast();
        return true;
    }

    /**
     * Handles an expired game timer.
     *
     * @return true if this call ended the game
     */
    public boolean gameTimeout() {
        return ending.checkTimeLimit();
    }

    private boolean hasExpired(String playerId) {
        if (game.ended) {
            throw new IllegalStateException("The game is over");
        }
        boolean isExpired = timeout(game.turnId);
        if (isExpired) {
            log.warn("Late command dropped: player={}", playerId);
        }
        return isExpired;
    }

    private void requireTurn(String playerId) {
        if (!game.active.equals(playerId)) {
            throw new RuleError(ErrorCode.NOT_YOUR_TURN, "It is another player's turn");
        }
    }

    private void requireTurn(String playerId, TurnState phase) {
        requireTurn(playerId);
        if (game.phase != phase) {
            throw new RuleError(ErrorCode.INVALID_TURN_PHASE, "This action is not possible in phase " + game.phase);
        }
    }

    private void requireActiveBonus(BonusType bonus) {
        if (game.activeBonus != bonus) {
            throw new RuleError(ErrorCode.INVALID_TURN_PHASE, "The bonus " + bonus + " is not active");
        }
    }

    private void executePush(String playerId, Push push, boolean isFixedLine) {
        game.board.push(push, game.players.values(), isFixedLine);
        game.player(playerId).pushes++;
        game.turnPushes.add(push);
        game.remainingPushes--;
        if (game.remainingPushes == 0) {
            game.phase = TurnState.WAITING_FOR_MOVE;
        }
        log.info("Pushed: player={}, push={}", playerId, push);
    }

    private void finishMovement(String playerId) {
        treasures.collectAtDestination(playerId);
        if (ending.hasReachedHome(playerId)) {
            // Clients need the final board before GAME_OVER, and no further turn may start.
            messages.broadcast();
            ending.checkHome(playerId);
            return;
        }
        game.advanceToNextPlayer();
        messages.broadcast();
    }
}
