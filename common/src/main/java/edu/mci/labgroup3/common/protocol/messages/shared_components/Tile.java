package edu.mci.labgroup3.common.protocol.messages.shared_components;

import java.util.List;

import edu.mci.labgroup3.common.model.BonusType;
import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import lombok.Data;
import lombok.NonNull;

@Data
public class Tile {
    @NonNull private List<Direction> entrances;
    @NonNull private Rotation rotation;
    private Treasure treasure; // nullable in the protocol
    private BonusType bonus; // nullable in the protocol
    @NonNull private Boolean isFixed;
}
