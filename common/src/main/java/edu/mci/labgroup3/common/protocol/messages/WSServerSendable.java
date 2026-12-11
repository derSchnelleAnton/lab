package edu.mci.labgroup3.common.protocol.messages;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import edu.mci.labgroup3.common.protocol.messages.ws_server.AchievementCatalog;
import edu.mci.labgroup3.common.protocol.messages.ws_server.AchievementUnlocked;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusCollected;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusSpawned;
import edu.mci.labgroup3.common.protocol.messages.ws_server.BonusUsed;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ConnectAck;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameError;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameOver;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStarted;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbySettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbyState;
import edu.mci.labgroup3.common.protocol.messages.ws_server.NextTreasure;
import edu.mci.labgroup3.common.protocol.messages.ws_server.PlayerDisconnected;
import edu.mci.labgroup3.common.protocol.messages.ws_server.PlayerUpdated;
import edu.mci.labgroup3.common.protocol.messages.ws_server.RematchStatus;
import edu.mci.labgroup3.common.protocol.messages.ws_server.ServerInfo;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TimeoutWarning;
import edu.mci.labgroup3.common.protocol.messages.ws_server.TreasureFound;

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "type",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = ServerInfo.class, name = ServerInfo.TYPE),
    @JsonSubTypes.Type(value = ConnectAck.class, name = ConnectAck.TYPE),
    @JsonSubTypes.Type(value = LobbySettings.class, name = LobbySettings.TYPE),
    @JsonSubTypes.Type(value = LobbyState.class, name = LobbyState.TYPE),
    @JsonSubTypes.Type(value = AchievementCatalog.class, name = AchievementCatalog.TYPE),
    @JsonSubTypes.Type(value = GameStarted.class, name = GameStarted.TYPE),
    @JsonSubTypes.Type(value = NextTreasure.class, name = NextTreasure.TYPE),
    @JsonSubTypes.Type(value = GameStateUpdate.class, name = GameStateUpdate.TYPE),
    @JsonSubTypes.Type(value = BonusSpawned.class, name = BonusSpawned.TYPE),
    @JsonSubTypes.Type(value = BonusCollected.class, name = BonusCollected.TYPE),
    @JsonSubTypes.Type(value = BonusUsed.class, name = BonusUsed.TYPE),
    @JsonSubTypes.Type(value = TreasureFound.class, name = TreasureFound.TYPE),
    @JsonSubTypes.Type(value = PlayerUpdated.class, name = PlayerUpdated.TYPE),
    @JsonSubTypes.Type(value = AchievementUnlocked.class, name = AchievementUnlocked.TYPE),
    @JsonSubTypes.Type(value = TimeoutWarning.class, name = TimeoutWarning.TYPE),
    @JsonSubTypes.Type(value = PlayerDisconnected.class, name = PlayerDisconnected.TYPE),
    @JsonSubTypes.Type(value = GameOver.class, name = GameOver.TYPE),
    @JsonSubTypes.Type(value = RematchStatus.class, name = RematchStatus.TYPE),
    @JsonSubTypes.Type(value = GameError.class, name = GameError.TYPE)
})
public interface WSServerSendable extends Sendable {

}
