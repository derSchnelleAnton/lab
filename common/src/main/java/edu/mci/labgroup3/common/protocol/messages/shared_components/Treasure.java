package edu.mci.labgroup3.common.protocol.messages.shared_components;

import lombok.Data;
import lombok.NonNull;

@Data
public class Treasure {
    @NonNull private Integer id;
    @NonNull private String name;
}
