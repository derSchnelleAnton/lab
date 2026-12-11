package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Push;

@Data
public class BonusUsed implements WSServerSendable {
    public static final String TYPE = "BONUS_USED";

    private String type = TYPE;
    @NonNull private BonusUsedData data;

    @Data
    public static class BonusUsedData {
        @NonNull private String playerId;
        @NonNull private BonusType bonusType;
        @NonNull private Details details;
    }

    /**
     * details is uniquely typed by bonusType in the protocol: BEAM names
     * targetCoordinates, SWAP swappedWithPlayerId, PUSH_FIXED the executed
     * insertion coordinates with rotation/direction, PUSH_TWICE both executed
     * pushes. Sent as soon as the effect is complete; always followed by a
     * full GAME_STATE_UPDATE. Absent variants are omitted from the JSON.
     */
    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Details {
        private Coordinates targetCoordinates; // BEAM
        private String swappedWithPlayerId; // SWAP
        private Push push; // PUSH_FIXED
        private List<Push> pushes; // PUSH_TWICE
    }
}
