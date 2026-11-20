package com.mcpk.protocol.core.model;

import lombok.Data;

@Data
public class BoundingBox {

  private final DoubleVec3 min;
  private final DoubleVec3 max;
}
