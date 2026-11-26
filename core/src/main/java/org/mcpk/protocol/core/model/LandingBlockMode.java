package org.mcpk.protocol.core.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.mcpk.protocol.core.io.WireEnum;

/// [Collisions - MCPK Wiki](https://www.mcpk.wiki/wiki/Collisions)
@RequiredArgsConstructor
public enum LandingBlockMode implements WireEnum {

  /// Will compare the bounding box with the players' hitbox at the landing tick.
  /// This will be what you want for any jump where you are trying to land on a block.
  LAND(0),

  /// Will use the player hitbox of the hit tick, which is one tick after the landing tick.
  /// You will want this, for example, when trying to bounce on slime.
  HIT(1),

  /// When trying to land a Z facing neo or trying to pass a blockage in the direction with less velocity for 1.14+
  Z_NEO(2),

  /// Will compare the player hitbox at every tick the player is close to the bounding box.
  /// You will want this when trying to catch a climbable block like ladders or vines.
  ENTER(3);

  @Getter
  private final int id;
}
