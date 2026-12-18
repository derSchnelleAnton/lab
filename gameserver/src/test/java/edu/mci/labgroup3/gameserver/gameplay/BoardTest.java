package edu.mci.labgroup3.gameserver.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.mci.labgroup3.common.domain.sprint1.Board;
import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.RuleError;
import edu.mci.labgroup3.common.domain.sprint1.Model.Tile;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.ErrorCode;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

class BoardTest {
    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11.1, FA-11.2: all four directions shift and wrap figures")
    void allFourDirectionsShiftAndWrapFigures() {
        for (var d : Direction.values()) {
            var f = new Fixtures();
            var b = f.game.board;
            boolean h = d == Direction.LEFT || d == Direction.RIGHT;
            int row = h ? 1 : d == Direction.DOWN ? 0 : 2,
                    col = h ? (d == Direction.RIGHT ? 0 : 2) : 1;
            var player = f.game.player("a");
            player.position =
                    new Position(
                            h ? 1 : (d == Direction.DOWN ? 2 : 0),
                            h ? (d == Direction.RIGHT ? 2 : 0) : 1);
            Tile outgoing = b.tile(player.position), incoming = b.spare();
            b.push(new Push(row, col, 0, d), f.game.players.values(), false);
            assertEquals(new Position(row, col), player.position);
            assertEquals(incoming, b.tile(player.position));
            assertEquals(outgoing, b.spare());
        }
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: reverse push rejected without mutation")
    void reversePushRejectedWithoutMutation() {
        var f = new Fixtures();
        var b = f.game.board;
        b.push(new Push(1, 0, 1, Direction.RIGHT), f.game.players.values(), false);
        var before = b.snapshot();
        var spare = b.spare();
        var position = f.game.player("a").position;
        var e =
                assertThrows(
                        RuleError.class,
                        () ->
                                b.push(
                                        new Push(1, 2, 0, Direction.LEFT),
                                        f.game.players.values(),
                                        false));
        assertEquals(ErrorCode.INVALID_PUSH, e.code);
        assertEquals(before, b.snapshot());
        assertEquals(spare, b.spare());
        assertEquals(position, f.game.player("a").position);
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11.1, FA-11.2: even index and invalid edge and rotation rejected")
    void evenIndexAndInvalidEdgeAndRotationRejected() {
        for (var p :
                List.of(
                        new Push(0, 0, 0, Direction.RIGHT),
                        new Push(1, 1, 0, Direction.RIGHT),
                        new Push(1, 0, 4, Direction.RIGHT),
                        new Push(-1, 0, 0, Direction.RIGHT))) {
            var f = new Fixtures();
            var before = f.game.board.snapshot();
            assertThrows(
                    RuleError.class, () -> f.game.board.push(p, f.game.players.values(), false));
            assertEquals(before, f.game.board.snapshot());
        }
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: absolute orientation does not accumulate")
    void absoluteOrientationDoesNotAccumulate() {
        var t = new Tile(Set.of(Direction.UP, Direction.RIGHT), 0, null, null, false);
        var rotated = t.orient(1);
        assertEquals(Set.of(Direction.RIGHT, Direction.DOWN), rotated.entrances());
        assertEquals(rotated, rotated.orient(1));
        assertEquals(t, rotated.orient(0));
    }

    @Test
    @org.junit.jupiter.api.DisplayName(
            "FA-11.1, FA-11.2: shortest path crosses occupied intermediate tile")
    void shortestPathCrossesOccupiedIntermediateTile() {
        var f = new Fixtures();
        f.game.player("b").position = new Position(0, 1);
        assertEquals(
                2,
                f.game.board.move(f.game.player("a"), new Position(0, 2), f.game.players.values()));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: occupied target rejected")
    void occupiedTargetRejected() {
        var f = new Fixtures();
        var e =
                assertThrows(
                        RuleError.class,
                        () ->
                                f.game.board.move(
                                        f.game.player("a"),
                                        new Position(2, 2),
                                        f.game.players.values()));
        assertEquals(ErrorCode.POSITION_OCCUPIED, e.code);
        assertEquals(new Position(0, 0), f.game.player("a").position);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: reciprocal entrances are required")
    void reciprocalEntrancesAreRequired() {
        var empty = new Tile(Set.of(), 0, null, null, false);
        var grid =
                new Tile[][] {{empty, empty, empty}, {empty, empty, empty}, {empty, empty, empty}};
        var b = new Board(grid, empty);
        assertEquals(Set.of(new Position(0, 0)), b.distances(new Position(0, 0)).keySet());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: unreachable target rejected")
    void unreachableTargetRejected() {
        var f = new Fixtures();
        var e =
                assertThrows(
                        RuleError.class,
                        () ->
                                f.game.board.move(
                                        f.game.player("a"),
                                        new Position(9, 9),
                                        f.game.players.values()));
        assertEquals(ErrorCode.TARGET_UNREACHABLE, e.code);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("FA-11.1, FA-11.2: rectangular board supported")
    void rectangularBoardSupported() {
        var t = new Tile(Set.of(), 0, null, null, false);
        var grid = new Tile[3][5];
        for (var row : grid) Arrays.fill(row, t);
        var b = new Board(grid, t);
        assertEquals(5, b.cols());
        b.push(new Push(1, 0, 0, Direction.RIGHT), List.of(), false);
        assertEquals(3, b.snapshot().size());
    }
}
