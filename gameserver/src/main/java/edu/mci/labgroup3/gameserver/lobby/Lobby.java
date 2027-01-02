package edu.mci.labgroup3.gameserver.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import edu.mci.labgroup3.common.domain.GameConfig;
import edu.mci.labgroup3.common.domain.RuleViolationException;
import edu.mci.labgroup3.common.model.ErrorCode;
import edu.mci.labgroup3.common.model.PlayerColor;

/**
 * The players of the game, in the order in which they joined.
 *
 * <p>This class does not lock itself. Every access has to happen under the
 * {@link edu.mci.labgroup3.gameserver.connection.StateLock}, which command handlers and the report of a lost
 * connection already hold.
 *
 * <p>Implements FA-06, FA-37, SA-02 and SA-05.
 */
public class Lobby {

    private final GameConfig config;
    private final UsernameValidator usernameValidator;
    private final IdentifierTokenGenerator tokenGenerator;
    private final List<LobbyMember> members = new ArrayList<>();
    private boolean isStarted;

    /**
     * Creates an empty lobby.
     *
     * @param config configuration of the game
     * @param usernameValidator check for the names of new members
     * @param tokenGenerator source of the tokens of new members
     */
    public Lobby(GameConfig config, UsernameValidator usernameValidator, IdentifierTokenGenerator tokenGenerator) {
        this.config = config;
        this.usernameValidator = usernameValidator;
        this.tokenGenerator = tokenGenerator;
    }

    /**
     * Gives a new player a seat. A rejected join changes nothing.
     *
     * @param username name as sent by the client
     * @return the new member
     * @throws RuleViolationException with {@code GAME_ALREADY_STARTED}, {@code LOBBY_FULL},
     *         {@code INVALID_COMMAND} for an invalid name or {@code USERNAME_TAKEN}, checked in this order
     */
    public LobbyMember join(String username) {
        if (isStarted) {
            throw new RuleViolationException(ErrorCode.GAME_ALREADY_STARTED, "The game has already started.");
        }
        if (members.size() >= config.maxPlayers()) {
            throw new RuleViolationException(ErrorCode.LOBBY_FULL, "The lobby is full.");
        }
        String name = usernameValidator.normalize(username);
        if (members.stream().anyMatch(member -> member.getUsername().equalsIgnoreCase(name))) {
            throw new RuleViolationException(ErrorCode.USERNAME_TAKEN, "This username is already taken.");
        }
        // The player id is public, so it must not be derived from the secret token.
        LobbyMember member = new LobbyMember(
                UUID.randomUUID().toString(), name, findFreeColor(), tokenGenerator.generate());
        members.add(member);
        return member;
    }

    /**
     * Returns all members, including those without a connection.
     *
     * @return unmodifiable snapshot in join order
     */
    public List<LobbyMember> getMembers() {
        return List.copyOf(members);
    }

    /**
     * Checks whether a player is the admin, which is the member who joined first.
     *
     * @param playerId id of the player
     * @return true for the admin
     */
    public boolean isAdmin(String playerId) {
        return !members.isEmpty() && members.getFirst().getPlayerId().equals(playerId);
    }

    /**
     * Records that a member has no connection any more. The seat and the name stay reserved for a reconnect.
     *
     * @param playerId id of the player
     * @return true if the member was connected before, false if nothing changed
     */
    public boolean markDisconnected(String playerId) {
        return members.stream()
                .filter(member -> member.getPlayerId().equals(playerId) && member.isConnected())
                .findFirst()
                .map(member -> {
                    member.disconnect();
                    return true;
                })
                .orElse(false);
    }

    /** Closes the lobby for new players. */
    public void startGame() {
        isStarted = true;
    }

    private PlayerColor findFreeColor() {
        return Arrays.stream(PlayerColor.values())
                .filter(color -> members.stream().noneMatch(member -> member.getPlayerColor() == color))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No player color is left."));
    }
}
