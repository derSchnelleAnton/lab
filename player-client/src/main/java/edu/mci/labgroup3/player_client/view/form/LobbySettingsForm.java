package edu.mci.labgroup3.player_client.view.form;

import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import edu.mci.labgroup3.common.protocol.messages.shared_components.GameSettings;
import edu.mci.labgroup3.common.protocol.messages.ws_server.LobbySettings;

import java.util.List;

public class LobbySettingsForm extends FormLayout {
    private final IntegerField rows = createField("lobby-view.settings.rows");
    private final IntegerField cols = createField("lobby-view.settings.cols");
    private final IntegerField maxPlayers = createField("lobby-view.settings.max-players");
    private final IntegerField treasureCardCount = createField("lobby-view.settings.treasure-card-count");
    private final IntegerField gameDuration = createField("lobby-view.settings.game-duration");
    private final IntegerField turnTimeout = createField("lobby-view.settings.turn-timeout");
    private final IntegerField bonusSpawnInterval = createField("lobby-view.settings.bonus-spawn-interval");

    private final List<IntegerField> fields = List.of(
            rows, cols, maxPlayers, treasureCardCount, gameDuration, turnTimeout, bonusSpawnInterval);

    public LobbySettingsForm() {
        fields.forEach(this::add);
        setEditable(false);
    }

    public void setEditable(boolean editable) {
        fields.forEach(field -> field.setReadOnly(!editable));
    }

    public void showSettings(LobbySettings.LobbySettingsData data) {
        var limits = data.getLimits();
        applyLimit(rows, limits.get("boardSize"));
        applyLimit(cols, limits.get("boardSize"));
        applyLimit(maxPlayers, limits.get("maxPlayers"));
        applyLimit(treasureCardCount, limits.get("treasureCardCount"));
        applyLimit(gameDuration, limits.get("gameDurationInSeconds"));
        applyLimit(turnTimeout, limits.get("turnTimeoutInSeconds"));
        applyLimit(bonusSpawnInterval, limits.get("bonusSpawnInterval"));

        var settings = data.getSettings();
        rows.setValue(settings.getBoardSize().getRows());
        cols.setValue(settings.getBoardSize().getCols());
        maxPlayers.setValue(settings.getMaxPlayers());
        treasureCardCount.setValue(settings.getTreasureCardCount());
        gameDuration.setValue(settings.getGameDurationInSeconds());
        turnTimeout.setValue(settings.getTurnTimeoutInSeconds());
        bonusSpawnInterval.setValue(settings.getBonusSpawnInterval());
    }

    public boolean isValid() {
        return fields.stream().allMatch(field -> field.getValue() != null && !field.isInvalid());
    }

    public GameSettings getSettings() {
        return new GameSettings(
                new GameSettings.BoardSize(rows.getValue(), cols.getValue()),
                maxPlayers.getValue(),
                treasureCardCount.getValue(),
                gameDuration.getValue(),
                turnTimeout.getValue(),
                bonusSpawnInterval.getValue());
    }

    // ---------------------- private helper methods ----------------------

    private void applyLimit(IntegerField field, LobbySettings.LobbySettingsData.GameSettingLimit limit) {
        if (limit == null) {
            return;
        }

        field.setMin(limit.getMinimum());

        if (limit.getMaximum() != null) {
            field.setMax(limit.getMaximum());
            field.setHelperText(getTranslation("lobby-view.settings.limit-range",
                    limit.getMinimum(), limit.getMaximum()));
        } else {
            field.setHelperText(getTranslation("lobby-view.settings.limit-min",
                    limit.getMinimum()));
        }
    }

    private IntegerField createField(String translationKey) {
        IntegerField field = new IntegerField(getTranslation(translationKey));
        field.setStepButtonsVisible(true);
        return field;
    }
}
