package com.mcpk.protocol.core.model;

/// Determines when a player's hitbox counts as having reached a [BoundingBox], e.g. a finish.
///
/// Serialized by ordinal, so new modes must only ever be appended.
public enum TriggerMode {

  /// The player's hitbox intersects the box. Typically used for pressure plate finishes.
  Intersect,

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is above the box's maxY.
  IntersectXZAboveY,

  /// The player's hitbox intersects the box on the XZ plane,
  /// and the player's minY is equal to the box's maxY.
  IntersectXZSameY
}
