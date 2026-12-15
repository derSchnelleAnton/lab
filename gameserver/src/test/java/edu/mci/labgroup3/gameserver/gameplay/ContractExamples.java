package edu.mci.labgroup3.gameserver.gameplay;

import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;
import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;

import java.util.List;

/** Actual serialized output for independent schema checks; no handcrafted result JSON. */
public final class ContractExamples {
    private static void collect(Fixtures fixture, List<String> output) {
        output.addAll(fixture.a.inbox);
        output.addAll(fixture.b.inbox);
    }

    public static void main(String[] args) throws java.io.IOException {
        var output = new java.util.ArrayList<String>();
        var f = new Fixtures(new Treasure(1, "Krone"), List.of(new Treasure(1, "Krone")));
        f.messages.broadcast();
        f.treasures.start();
        f.flow.pass("a");
        f.flow.push("a", new Push(1, 0, 1, Direction.RIGHT));
        f.flow.move("a", new Position(1, 2));
        f.messages.error("a", ErrorCode.INVALID_TURN_PHASE, "MOVE_FIGURE");
        collect(f, output);
        var second = new Fixtures();
        second.game.player("a").bonuses.add(BonusType.PUSH_TWICE);
        second.flow.activate("a", BonusType.PUSH_TWICE);
        second.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        second.flow.push("a", new Push(0, 1, 0, Direction.DOWN));
        collect(second, output);
        var fixed = new Fixtures(5);
        fixed.game.player("a").bonuses.add(BonusType.PUSH_FIXED);
        fixed.flow.activate("a", BonusType.PUSH_FIXED);
        fixed.flow.fixedPush("a", new Push(2, 0, 1, Direction.RIGHT));
        collect(fixed, output);
        var beam = new Fixtures();
        beam.game.player("a").bonuses.add(BonusType.BEAM);
        beam.flow.activate("a", BonusType.BEAM);
        beam.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        beam.flow.beam("a", new Position(1, 1));
        collect(beam, output);
        var swap = new Fixtures();
        swap.game.player("a").bonuses.add(BonusType.SWAP);
        swap.flow.activate("a", BonusType.SWAP);
        swap.flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
        swap.flow.swap("a", "b");
        collect(swap, output);
        var winner = new Fixtures();
        winner.game.player("a").cards.clear();
        winner.game.player("a").achievements.add("RUNNER");
        winner.movePhase();
        winner.game.player("a").position = new Position(0, 1);
        winner.flow.move("a", new Position(0, 0));
        collect(winner, output);
        var timed = new Fixtures();
        timed.game.player("b").achievementPoints = 20;
        timed.clock.now = timed.game.endTime;
        timed.flow.gameTimeout();
        collect(timed, output);
        java.nio.file.Files.write(java.nio.file.Path.of(args[0]), output);
    }
}
