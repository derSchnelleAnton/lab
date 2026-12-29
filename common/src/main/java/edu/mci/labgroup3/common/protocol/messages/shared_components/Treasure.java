package edu.mci.labgroup3.common.protocol.messages.shared_components;

import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class Treasure {
    @NonNull private Integer id;
    private String name;
}
