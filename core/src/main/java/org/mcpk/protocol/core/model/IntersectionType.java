package org.mcpk.protocol.core.model;

/// Determines when a player's hitbox counts as having reached a [BoundingBox], e.g. a finish.
public enum IntersectionType {

  /// The player's hitbox intersects the box. Typically used for pressure plate finishes.
  INTERSECT,

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is above the box's maxY.
  INTERSECT_XZ_ABOVE_Y,

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is equal to the box's maxY.
  INTERSECT_XZ_SAME_Y
}
