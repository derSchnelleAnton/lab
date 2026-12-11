package edu.mci.labgroup3.common.protocol.messages.shared_components;

import lombok.Data;
import lombok.NonNull;

@Data
public class Coordinates {
    @NonNull private Integer row;
    @NonNull private Integer column;
}
