package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import edu.mci.labgroup3.common.model.TurnState;

public class TurnStatusComponent extends Div {

    public TurnStatusComponent() {
        addClassName("lab-status");
        getElement().setAttribute("role", "status"); // Änderungen werden vom Screenreader vorgelesen
    }

    public void update(BoardModel board) {
        removeAll();
        PlayerModel active = board.activePlayer().orElse(null);
        setClassName("lab-status--own", active != null && active.own());

        if (active != null) {
            add(new PawnComponent(active));
        }

        Span player = new Span(playerText(active));
        player.addClassName("lab-status__player");
        Span phase = new Span(getTranslation(phaseKey(board.turnState())));
        phase.addClassName("lab-status__phase");
        Div text = new Div(player, phase);
        text.addClassName("lab-status__text");
        add(text);

        if (board.turnState() == TurnState.WAITING_FOR_PUSH) {
            Image icon = new Image("labyrinth/ui/einschub_alle_richtungen.svg", "");
            icon.addClassName("lab-status__icon");
            add(icon);
        }
    }

    private static String phaseKey(TurnState turnState) {
        return switch (turnState) {
            case WAITING_FOR_BONUS_USE -> "game-board-view.phase.bonus";
            case WAITING_FOR_PUSH -> "game-board-view.phase.insert";
            case WAITING_FOR_MOVE -> "game-board-view.phase.move";
            case null -> "game-board-view.phase.unknown";
        };
    }

    private String playerText(PlayerModel active) {
        if (active == null) {
            return getTranslation("game-board-view.turn.nobody");
        }
        return active.own()
                ? getTranslation("game-board-view.turn.own")
                : getTranslation("game-board-view.turn.other", active.username());
    }
}