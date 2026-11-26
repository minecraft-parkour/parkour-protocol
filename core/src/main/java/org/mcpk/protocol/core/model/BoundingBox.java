package org.mcpk.protocol.core.model;

import lombok.Data;
import lombok.NonNull;

@Data
public class BoundingBox {

  @NonNull
  private final DoubleVec3 min;
  @NonNull
  private final DoubleVec3 max;
}
