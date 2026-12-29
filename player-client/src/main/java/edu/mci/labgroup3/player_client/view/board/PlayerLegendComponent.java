package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

import java.util.List;

public class PlayerLegendComponent extends Div {

    public PlayerLegendComponent() {
        addClassName("lab-legend");
        getElement().setAttribute("role", "list");
    }

    public void update(List<PlayerModel> pawns) {
        removeAll();
        pawns.forEach(pawn -> add(createEntry(pawn)));
    }

    private Div createEntry(PlayerModel pawn) {
        Span name = new Span(pawn.own()
                ? getTranslation("game-board-view.legend.own", pawn.username())
                : pawn.username());
        name.addClassName("lab-legend__name");
        Span style = new Span(getTranslation(pawn.style().getTranslationKey()));
        style.addClassName("lab-legend__style");
        Span treasures = new Span(getTranslation("game-board-view.legend.treasures", pawn.remainingTreasures()));
        treasures.addClassName("lab-legend__style");
        Div text = new Div(name, style, treasures);
        text.addClassName("lab-legend__text");

        String statusKey = statusKey(pawn);
        if (statusKey != null) {
            Span status = new Span(getTranslation(statusKey));
            status.addClassName("lab-legend__status");
            text.add(status);
        }

        Div entry = new Div(new PawnComponent(pawn), text);
        entry.addClassName("lab-legend__entry");
        entry.setClassName("lab-legend__entry--active", pawn.active());
        entry.setClassName("lab-legend__entry--left", pawn.left());
        entry.getElement().setAttribute("role", "listitem");
        if (pawn.active()) {
            entry.getElement().setAttribute("aria-current", "true");
        }
        return entry;
    }

    private static String statusKey(PlayerModel pawn) {
        if (pawn.left()) {
            return "game-board-view.legend.left";
        }
        if (pawn.aiControlled()) {
            return "game-board-view.legend.ai";
        }
        return pawn.connected() ? null : "game-board-view.legend.disconnected";
    }
}