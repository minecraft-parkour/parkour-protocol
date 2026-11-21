package com.mcpk.protocol.core.model;

import lombok.Data;
import org.jspecify.annotations.Nullable;

/// A split of a parkour: a box the player passes on the way to the finish,
/// which divides the run into segments the client can time separately.
@Data
public class Split {

  /// The box the player has to reach to complete the split.
  private final BoundingBox box;
  /// Determines when the player counts as having reached the [#box].
  private final IntersectionType intersectionType;
  /// The split's display name, e.g. `Ladder`, or `null` to let the client name it.
  private final @Nullable String name;
  /// The player's personal best time to this split in ticks since the start,
  /// or `null` if they have not reached it yet.
  private final @Nullable Long personalBest;
}
