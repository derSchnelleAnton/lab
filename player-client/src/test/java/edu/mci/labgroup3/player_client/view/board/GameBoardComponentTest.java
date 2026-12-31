package edu.mci.labgroup3.player_client.view.board;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.NativeButton;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import edu.mci.labgroup3.common.model.TurnState;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GameBoardComponentTest {

    private static final Coordinates START = new Coordinates(0, 0);
    private static final Coordinates REACHABLE = new Coordinates(0, 1);

    private final List<InsertPosition> chosenInserts = new ArrayList<>();
    private final List<Coordinates> chosenTargets = new ArrayList<>();
    private final GameBoardComponent gameBoard = new GameBoardComponent(chosenInserts::add, chosenTargets::add);

    // ---------- Insert positions ----------

    @Test
    @DisplayName("every arrow reports its own insert position")
    void clickOnArrows_reportsInsertPositions() {
        gameBoard.update(board(TurnState.WAITING_FOR_PUSH, null));

        insertButtons().forEach(GameBoardComponentTest::click);

        assertThat(chosenInserts).containsExactlyInAnyOrder(
                new InsertPosition(new Coordinates(1, 0), Direction.RIGHT),
                new InsertPosition(new Coordinates(1, 2), Direction.LEFT),
                new InsertPosition(new Coordinates(0, 1), Direction.DOWN),
                new InsertPosition(new Coordinates(2, 1), Direction.UP));
    }

    @Test
    @DisplayName("disables only the arrow that would reverse the last push")
    void update_withLastPush_disablesReverseArrow() {
        InsertPosition lastPush = new InsertPosition(new Coordinates(1, 0), Direction.RIGHT);

        gameBoard.update(board(TurnState.WAITING_FOR_PUSH, lastPush));

        assertThat(insertButtons().stream().filter(Button::isEnabled).toList()).hasSize(3);
    }

    @Test
    @DisplayName("shows the arrows only in the push phase")
    void update_inMovePhase_hidesArrows() {
        gameBoard.update(board(TurnState.WAITING_FOR_MOVE, null));

        assertThat(insertButtons().stream().filter(Button::isVisible).toList()).isEmpty();
    }

    // ---------- Move targets ----------

    @Test
    @DisplayName("a click on a reachable field reports its position")
    void clickOnReachableField_reportsTarget() {
        gameBoard.update(board(TurnState.WAITING_FOR_MOVE, null));

        targets().forEach(GameBoardComponentTest::click);

        assertThat(chosenTargets).containsExactly(REACHABLE);
    }

    @Test
    @DisplayName("offers no move targets in the push phase")
    void update_inPushPhase_offersNoTargets() {
        gameBoard.update(board(TurnState.WAITING_FOR_PUSH, null));

        assertThat(targets()).isEmpty();
    }

    // ---------- private helper methods ----------
    
    private static BoardModel board(TurnState turnState, InsertPosition lastPush) {
        TileModel tile = new TileModel(
                Set.of(Direction.UP, Direction.RIGHT), Rotation.ROTATION_0, null, null, false);
        PlayerModel ownPlayer = new PlayerModel("p-101", "Alice", PawnStyle.RED,
                START, START, 6, true, true, true, false, false);
        return new BoardModel(3, 3, Collections.nCopies(9, tile), tile,
                List.of(ownPlayer), Set.of(REACHABLE), turnState, lastPush);
    }

    private List<Button> insertButtons() {
        return gameBoard.getChildren()
                .filter(Button.class::isInstance).map(Button.class::cast).toList();
    }

    private List<NativeButton> targets() {
        return gameBoard.getChildren()
                .filter(TileComponent.class::isInstance)
                .flatMap(Component::getChildren)
                .filter(NativeButton.class::isInstance).map(NativeButton.class::cast).toList();
    }

    private static void click(Component component) {
        ComponentUtil.fireEvent(component, new ClickEvent<>(component));
    }
}