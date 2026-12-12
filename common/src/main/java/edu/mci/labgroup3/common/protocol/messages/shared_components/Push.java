package edu.mci.labgroup3.common.protocol.messages.shared_components;

import edu.mci.labgroup3.common.model.Direction;
import edu.mci.labgroup3.common.model.Rotation;
import lombok.Data;
import lombok.NonNull;

@Data
public class Push {
    @NonNull private Integer rowIndex;
    @NonNull private Integer columnIndex;
    @NonNull private Rotation rotation;
    @NonNull private Direction direction;
}
