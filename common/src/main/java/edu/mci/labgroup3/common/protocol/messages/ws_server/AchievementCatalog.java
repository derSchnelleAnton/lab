package edu.mci.labgroup3.common.protocol.messages.ws_server;

import java.util.List;

import lombok.Data;
import lombok.NonNull;

import edu.mci.labgroup3.common.protocol.messages.WSServerSendable;

@Data
public class AchievementCatalog implements WSServerSendable {
    public static final String TYPE = "ACHIEVEMENT_CATALOG";

    private String type = TYPE;
    @NonNull private AchievementCatalogData data;

    @Data
    public static class AchievementCatalogData {
        @NonNull private List<Entry> achievements;

        @Data
        public static class Entry {
            @NonNull private String achievement;
            @NonNull private String description;
        }
    }
}
