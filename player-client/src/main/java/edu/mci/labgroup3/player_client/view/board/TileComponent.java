package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import edu.mci.labgroup3.common.model.BonusType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class TileComponent extends Div {

    private final String positionLabel;
    private TileModel shownTile;
    private List<PlayerModel> shownPawns;
    private List<PlayerModel> shownHomes;
    private boolean shownReachable;
    private final Runnable selectHandler;

    public TileComponent(String positionLabel) {
        this(positionLabel, () -> {
        });
    }

    public TileComponent(String positionLabel, Runnable selectHandler) {
        this.positionLabel = positionLabel;
        this.selectHandler = selectHandler;
        addClassName("lab-tile");
    }

    public void update(TileModel tile, List<PlayerModel> pawns, List<PlayerModel> homes, boolean reachable) {
        if (Objects.equals(tile, shownTile) && Objects.equals(pawns, shownPawns)
                && Objects.equals(homes, shownHomes) && reachable == shownReachable) {
            return;
        }
        shownTile = tile;
        shownPawns = pawns;
        shownHomes = homes;
        shownReachable = reachable;

        removeAll();
        setClassName("lab-tile--fixed", tile.fixed());
        setClassName("lab-tile--occupied", !pawns.isEmpty());

        if (tile.imagePath() != null) {
            add(decorative(tile.imagePath(), "lab-tile__path"));
        }
        homes.forEach(home -> add(decorative(home.style().markerPath(), "lab-tile__home")));
        if (tile.treasureId() != null) {
            add(createTreasure(tile.treasureId()));
        }
        if (tile.bonus() != null) {
            Span bonus = new Span(bonusSymbol(tile.bonus()));
            bonus.addClassName("lab-tile__bonus");
            add(bonus);
        }
        if (!pawns.isEmpty()) {
            Div overlay = new Div();
            overlay.addClassNames("lab-tile__pawns", "lab-tile__pawns--" + Math.min(pawns.size(), 5));
            pawns.forEach(pawn -> overlay.add(new PawnComponent(pawn)));
            add(overlay);
        }

        String description = describe(tile, pawns, homes, reachable);
        getElement().setAttribute("role", reachable ? "group" : "img");
        getElement().setAttribute("aria-label", description);
        getElement().setAttribute("title", description);
        if (reachable) {
            add(createTarget(description));
        }
    }

    private NativeButton createTarget(String description) {
        NativeButton target = new NativeButton("", _ -> selectHandler.run());
        target.addClassName("lab-tile__target");
        target.getElement().setAttribute("aria-label", description);
        return target;
    }

    private static Component createTreasure(int treasureId) {
        return TreasureSymbol.getTreasureSymbolFromId(treasureId)
                .<Component>map(symbol -> decorative(symbol.imagePath(), "lab-tile__treasure"))
                .orElseGet(() -> {
                    Span unknown = new Span("?");
                    unknown.addClassNames("lab-tile__treasure", "lab-tile__treasure--unknown");
                    return unknown;
                });
    }

    private static String bonusSymbol(BonusType bonus) {
        return switch (bonus) {
            case BEAM -> "↗";
            case SWAP -> "⇄";
            case PUSH_FIXED -> "⇥";
            case PUSH_TWICE -> "2×";
        };
    }

    private String describe(TileModel tile, List<PlayerModel> pawns, List<PlayerModel> homes, boolean reachable) {
        List<String> parts = new ArrayList<>();
        parts.add(positionLabel);
        parts.add(tile.openings().isEmpty()
                ? getTranslation("game-board-view.tile.closed")
                : getTranslation("game-board-view.tile.open", tile.openings().stream()
                .sorted()
                .map(direction -> getTranslation("game-board-view.direction." + direction.name()))
                .collect(Collectors.joining(", "))));
        if (tile.treasureId() != null) {
            parts.add(getTranslation("game-board-view.tile.treasure", TreasureSymbol.getTreasureSymbolFromId(tile.treasureId())
                    .map(symbol -> getTranslation(symbol.getTranslationKey()))
                    .orElse("?")));
        }
        if (tile.bonus() != null) {
            parts.add(getTranslation("game-board-view.tile.bonus",
                    getTranslation("game-board-view.bonus." + tile.bonus().name())));
        }
        if (tile.fixed()) {
            parts.add(getTranslation("game-board-view.tile.fixed"));
        }
        if (reachable) {
            parts.add(getTranslation("game-board-view.tile.reachable"));
        }
        homes.forEach(home -> parts.add(getTranslation("game-board-view.tile.home", home.username())));
        pawns.forEach(pawn -> parts.add(getTranslation("game-board-view.tile.pawn",
                pawn.username(), getTranslation(pawn.style().getTranslationKey()))));
        return String.join(". ", parts);
    }

    private static Image decorative(String path, String className) {
        Image image = new Image(path, "");
        image.addClassName(className);
        return image;
    }
}