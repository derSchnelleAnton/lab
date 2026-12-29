package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;

public class PawnComponent extends Div {

    public PawnComponent(PlayerModel pawn) {
        addClassName("lab-pawn");
        setClassName("lab-pawn--active", pawn.active());

        Image figure = new Image(pawn.style().pawnPath(), "");
        figure.addClassName("lab-pawn__figure");
        Image marker = new Image(pawn.style().markerPath(), "");
        marker.addClassName("lab-pawn__marker");
        add(figure, marker);
    }
}
