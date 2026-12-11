package edu.mci.labgroup3.common.protocol.messages.ws_server;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class AchievementUnlocked implements WSServerSendable {
    public static final String TYPE = "ACHIEVEMENT_UNLOCKED";

    private String type = TYPE;
    @NonNull private AchievementUnlockedData data;

    @Data
    public static class AchievementUnlockedData {
        @NonNull private String playerId;
        @NonNull private String achievement; // Not an enum; can be specified in achievement catalog
        @NonNull private String description;
        @NonNull private Integer points;
    }
}
