package org.mcpk.protocol.core.model;

import lombok.Data;
import lombok.NonNull;
import org.jspecify.annotations.Nullable;

/// A split of a parkour: a box the player passes on the way, which divides the run into segments
/// the client can time separately. The finish is a split too, the one that ends the run.
@Data
public class Split {

  /// The box the player has to reach to complete the split.
  @NonNull
  private final BoundingBox box;
  /// Determines when the player counts as having reached the [#box].
  @NonNull
  private final IntersectionType intersectionType;
  /// The split's display name, e.g. `Ladder`, or `null` to let the client name it.
  private final @Nullable String name;
  /// The player's personal best time to this split in ticks since the start,
  /// or `null` if they have not reached it yet. For the finish, this is the personal best on the whole parkour.
  private final @Nullable Long personalBest;
}
