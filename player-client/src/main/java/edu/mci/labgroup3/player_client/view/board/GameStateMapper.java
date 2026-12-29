package edu.mci.labgroup3.player_client.view.board;

import edu.mci.labgroup3.common.protocol.messages.shared_components.Coordinates;
import edu.mci.labgroup3.common.protocol.messages.shared_components.Tile;
import edu.mci.labgroup3.common.protocol.messages.ws_server.GameStateUpdate;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class GameStateMapper {

    private GameStateMapper() {
    }

    public static BoardModel toBoardModel(GameStateUpdate.GameStateUpdateData state, String ownPlayerId) {
        var board = state.getBoard();
        var turn = state.getCurrentTurnInfo();
        var lastPush = board.getLastPush();

        List<PlayerModel> pawns = state.getPlayers().stream()
                .map(player -> new PlayerModel(
                        player.getPlayerId(),
                        player.getUsername(),
                        PawnStyle.getColor(player.getPlayerColor()),
                        player.getCurrentPosition(),
                        player.getHomePosition(),
                        player.getRemainingTreasureCount(),
                        Objects.equals(player.getPlayerId(), turn.getActivePlayerId()),
                        Objects.equals(player.getPlayerId(), ownPlayerId),
                        player.getIsConnected(),
                        player.getHasLeft(),
                        player.getIsAiControlled()))
                .toList();

        Set<Coordinates> reachable = Set.copyOf(turn.getReachablePositions());

        return new BoardModel(board.getRows(), board.getCols(),
                board.getTiles().stream().flatMap(Collection::stream).map(GameStateMapper::toTileModel).toList(),
                toTileModel(board.getSpareTile()),
                pawns,
                reachable,
                turn.getTurnState(),
                lastPush == null ? null : new InsertPosition(
                        new Coordinates(lastPush.getRowIndex(), lastPush.getColumnIndex()),
                        lastPush.getDirection()));
    }

    public static TileModel toTileModel(Tile tile) {
        if (tile == null) {
            return null;
        }
        return new TileModel(Set.copyOf(tile.getEntrances()),
                tile.getRotation(),
                tile.getTreasure() == null ? null : tile.getTreasure().getId(),
                tile.getBonus(),
                tile.getIsFixed());
    }
}