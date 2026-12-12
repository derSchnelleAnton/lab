package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;

@Data
public class BonusSpawned implements WSServerSendable {
    public static final String TYPE = "BONUS_SPAWNED";

    private String type = TYPE;
    @NonNull private BonusSpawnedData data;

    @Data
    public static class BonusSpawnedData {
        @NonNull private String bonusId;
        @NonNull private BonusType bonusType;
        @NonNull private Coordinates position;
    }
}
