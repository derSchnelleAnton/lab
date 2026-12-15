package edu.mci.labgroup3.gameserver.gameplay;

import edu.mci.labgroup3.common.domain.sprint1.Board;
import edu.mci.labgroup3.common.domain.sprint1.Model.Game;
import edu.mci.labgroup3.common.domain.sprint1.Model.Player;
import edu.mci.labgroup3.common.domain.sprint1.Model.Position;
import edu.mci.labgroup3.common.domain.sprint1.Model.Push;
import edu.mci.labgroup3.common.domain.sprint1.Model.Tile;
import edu.mci.labgroup3.common.domain.sprint1.Model.Treasure;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.gameserver.gameplay.Messages.Bus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

final class Fixtures {
    static final class Time extends Clock {
        Instant now = Instant.parse("2026-12-10T19:00:00Z");

        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zone) {
            if (!ZoneOffset.UTC.equals(zone)) throw new UnsupportedOperationException();
            return this;
        }

        public Instant instant() {
            return now;
        }
    }

    static final class Session implements Messages.Session {
        final String id;
        final List<String> inbox = new ArrayList<>();
        boolean fail;

        Session(String id) {
            this.id = id;
        }

        public String playerId() {
            return id;
        }

        public void send(String json) {
            if (fail) throw new IllegalStateException("offline");
            inbox.add(json);
        }
    }

    final Time clock = new Time();
    final Bus bus = new Bus((session, error) -> {});
    final Session a = new Session("a"), b = new Session("b");
    final Game game;
    final Messages messages;
    final Treasures treasures;
    final Ending ending;
    final GameFlow flow;

    Fixtures() {
        this(null, List.of(new Treasure(1, "Krone")));
    }

    Fixtures(int size) {
        this(null, List.of(new Treasure(1, "Krone")), size);
    }

    Fixtures(Treasure target, List<Treasure> cards) {
        this(target, cards, 3);
    }

    private Fixtures(Treasure target, List<Treasure> cards, int size) {
        var sides = EnumSet.allOf(Direction.class);
        var tiles = new Tile[size][size];
        for (int rr = 0; rr < size; rr++)
            for (int c = 0; c < size; c++)
                tiles[rr][c] = new Tile(sides, 0, rr == 1 && c == 1 ? target : null, null, false);
        var board = new Board(tiles, new Tile(sides, 0, null, null, false));
        var p1 =
                new Player(
                        "a",
                        "Alice",
                        "RED",
                        new Position(0, 0),
                        new Position(0, 0),
                        "SECRET_TOKEN_A",
                        cards);
        var p2 =
                new Player(
                        "b",
                        "Bob",
                        "BLUE",
                        new Position(size - 1, size - 1),
                        new Position(size - 1, size - 1),
                        "SECRET_TOKEN_B",
                        List.of(new Treasure(23, "PRIVATE_CARD_B")));
        game = new Game(board, List.of(p1, p2), clock, Duration.ofSeconds(30));
        bus.add(a);
        bus.add(b);
        messages = new Messages(game, bus);
        treasures = new Treasures(game, bus, 10);
        ending = new Ending(game, bus, 0);
        flow = new GameFlow(game, messages, treasures, ending);
    }

    void movePhase() {
        flow.pass("a");
        flow.push("a", new Push(1, 0, 0, Direction.RIGHT));
    }
}
