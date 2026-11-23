package org.mcpk.protocol.e2e;

import org.mcpk.protocol.core.model.BoundingBox;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.model.DoubleVec3;
import org.mcpk.protocol.core.model.IntersectionType;
import org.mcpk.protocol.core.model.LandingBlockMode;
import org.mcpk.protocol.core.model.Split;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.AddLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourJoinPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourLeavePacket;
import org.mcpk.protocol.core.packet.clientbound.RemoveLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/// The fixed sequence of packets every e2e test server sends after a session started, and every
/// e2e test mod checks on arrival.
///
/// The scenario covers every clientbound packet type, including nullable fields both set and
/// unset, so a client that passes it decoded each field correctly.
///
/// Shared as source by every e2e build, so it must stay plain Java 8 without Lombok.
public final class E2EScenario {

  /// Fixed, so the client can check that the remove packet names the block that was added.
  public static final UUID LANDING_BLOCK_ID = UUID.fromString("6f1c2a52-8e4b-4d0e-9a51-3c1f0e2b7d10");

  private E2EScenario() {
  }

  /// @return the packets in the order the server sends them
  public static List<ClientboundPacket> packets() {
    Split ladder = new Split(box(5, 64, 5, 6, 65, 6), IntersectionType.INTERSECT_XZ_SAME_Y, "Ladder", null);
    Split neo = new Split(box(-3.5, 70.25, 12, -2.5, 71, 13), IntersectionType.INTERSECT_XZ_ABOVE_Y, null, 1234L);
    Split finish = new Split(box(10, 64, 10, 11, 65, 11), IntersectionType.INTERSECT, null, 98765L);

    return Collections.unmodifiableList(Arrays.<ClientboundPacket>asList(
      new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS),
      new ParkourJoinPacket("E2E Parkour", "Hard", new DoubleVec3(0.5, 64, -0.5), Arrays.asList(ladder, neo), finish),
      new AddLandingBlockPacket(LANDING_BLOCK_ID, box(1, 63, 1, 2, 64, 2), LandingBlockMode.ENTER),
      new RemoveLandingBlockPacket(LANDING_BLOCK_ID),
      new ParkourLeavePacket(),
      // A second join without difficulty and splits, to cover the empty/null encodings.
      new ParkourJoinPacket("E2E Minimal", null, new DoubleVec3(0, 0, 0), Collections.<Split>emptyList(), finish),
      new RevokePermissionPacket(CommonPermissions.EXECUTE_MACROS)
    ));
  }

  /// @return the descriptions of [#packets()], in order
  public static List<String> expected() {
    List<String> result = new ArrayList<>();
    for (ClientboundPacket packet : packets()) {
      result.add(describe(packet));
    }
    return result;
  }

  /// Describes a packet with every field it carries. Packets have no `equals`, so the client
  /// compares descriptions instead. The models are Lombok `@Data` classes, whose `toString`
  /// lists all their fields.
  public static String describe(ClientboundPacket packet) {
    if (packet instanceof GrantPermissionPacket) {
      return "Grant(" + ((GrantPermissionPacket) packet).getPermission() + ")";
    }
    if (packet instanceof RevokePermissionPacket) {
      return "Revoke(" + ((RevokePermissionPacket) packet).getPermission() + ")";
    }
    if (packet instanceof ParkourJoinPacket) {
      ParkourJoinPacket join = (ParkourJoinPacket) packet;
      return "Join(name=" + join.getName() + ", difficulty=" + join.getDifficulty()
        + ", start=" + join.getStartPosition() + ", splits=" + join.getSplits() + ", finish=" + join.getFinish() + ")";
    }
    if (packet instanceof ParkourLeavePacket) {
      return "Leave()";
    }
    if (packet instanceof AddLandingBlockPacket) {
      AddLandingBlockPacket add = (AddLandingBlockPacket) packet;
      return "AddLandingBlock(id=" + add.getId() + ", box=" + add.getBoundingBox() + ", mode=" + add.getMode() + ")";
    }
    if (packet instanceof RemoveLandingBlockPacket) {
      return "RemoveLandingBlock(id=" + ((RemoveLandingBlockPacket) packet).getId() + ")";
    }
    return packet.getClass().getSimpleName() + "(?)";
  }

  /// @return a short name for log lines, e.g. `Join`
  public static String shortName(ClientboundPacket packet) {
    String description = describe(packet);
    return description.substring(0, description.indexOf('('));
  }

  private static BoundingBox box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    return new BoundingBox(new DoubleVec3(minX, minY, minZ), new DoubleVec3(maxX, maxY, maxZ));
  }
}
