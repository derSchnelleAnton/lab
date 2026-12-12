package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.time.OffsetDateTime;
import java.util.List;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.PlayerColor;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import lombok.Data;
import lombok.NonNull;

@Data
public class GameStateUpdate implements WSServerSendable {
    public static final String TYPE = "GAME_STATE_UPDATE";

    private String type = TYPE;
    @NonNull private GameStateUpdateData data;

    @Data
    public static class GameStateUpdateData {
        @NonNull private Board board;
        @NonNull private List<Player> players;
        @NonNull private CurrentTurnInfo currentTurnInfo;

        @Data
        public static class Board {
            @NonNull private Integer rows;
            @NonNull private Integer cols;
            @NonNull private List<List<Tile>> tiles;
            @NonNull private Tile spareTile;
            private Push lastPush; // optional in the protocol, omitted in the initial state
        }

        @Data
        public static class Player {
            @NonNull private String playerId;
            @NonNull private String username;
            @NonNull private PlayerColor playerColor;
            private Coordinates currentPosition; // nullable: null exactly when hasLeft is true and the figure was removed
            @NonNull private Coordinates homePosition;
            @NonNull private Integer remainingTreasureCount;
            @NonNull private List<BonusType> availableBonuses;
            @NonNull private Boolean isConnected;
            @NonNull private Boolean hasLeft;
            @NonNull private Boolean isAiControlled;
        }

        @Data
        public static class CurrentTurnInfo {
            @NonNull private String activePlayerId;
            @NonNull private TurnState turnState;
            @NonNull private OffsetDateTime turnEndTime; // ISO-8601 UTC with Z suffix
            @NonNull private List<Coordinates> reachablePositions;
            private BonusType activeBonus; // nullable in the protocol, null without an active bonus
            @NonNull private Integer remainingPushes;
        }
    }
}
