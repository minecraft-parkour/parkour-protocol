package org.mcpk.protocol.core.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.mcpk.protocol.core.io.WireEnum;

/// Determines when a player's hitbox counts as having reached a [BoundingBox], e.g. a finish.
@RequiredArgsConstructor
public enum IntersectionType implements WireEnum {

  /// The player's hitbox intersects the box. Typically used for pressure plate finishes.
  INTERSECT(0),

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is above the box's maxY.
  INTERSECT_XZ_ABOVE_Y(1),

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is equal to the box's maxY.
  INTERSECT_XZ_SAME_Y(2);

  @Getter
  private final int id;
}
