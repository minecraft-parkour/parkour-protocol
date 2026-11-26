package org.mcpk.protocol.core;

import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.mcpk.protocol.core.exception.PacketTooLargeException;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.model.BoundingBox;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.model.DoubleVec3;
import org.mcpk.protocol.core.model.IntersectionType;
import org.mcpk.protocol.core.model.LandingBlockMode;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.model.Split;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.packet.clientbound.*;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ParkourProtocolTest {

  private static final BoundingBox BOX = new BoundingBox(new DoubleVec3(10, 64, -10.5), new DoubleVec3(11, 65.5, -9.5));

  private final ParkourProtocol protocol = new ParkourProtocol();

  // The ids are part of the wire format and documented in the README; changing one breaks compatibility.
  @Test
  void packetsUseTheirDocumentedIds() {
    assertEquals(0, idOf(new ServerHelloPacket(ParkourProtocol.VERSION)));
    assertEquals(1, idOf(new ClientLoginPacket(ParkourProtocol.VERSION)));
    assertEquals(2, idOf(ServerLoginResultPacket.accepted()));
    assertEquals(3, idOf(new GrantPermissionPacket("p")));
    assertEquals(4, idOf(new RevokePermissionPacket("p")));
    assertEquals(5, idOf(minimalJoin()));
    assertEquals(6, idOf(new ParkourLeavePacket()));
    assertEquals(7, idOf(new AddLandingBlockPacket(UUID.randomUUID(), BOX, LandingBlockMode.LAND)));
    assertEquals(8, idOf(new RemoveLandingBlockPacket(UUID.randomUUID())));
  }

  @Test
  void handshakePacketsHaveTheExpectedBytes() {
    assertArrayEquals(new byte[]{0, 1}, this.protocol.serialize(new ServerHelloPacket(1)));
    assertArrayEquals(new byte[]{1, 1}, this.protocol.serialize(new ClientLoginPacket(1)));
    assertArrayEquals(new byte[]{2, 1, 0}, this.protocol.serialize(ServerLoginResultPacket.accepted()));
  }

  // The handshake must stay readable across protocol versions, so the rejection is pinned byte for byte.
  @Test
  void loginRejectionHasTheExpectedBytes() {
    PacketWriter expected = new PacketWriter();
    expected.writeVarInt(2);
    expected.writeBoolean(false);
    expected.writeBoolean(true);
    expected.writeString("CLIENT_OUTDATED");

    assertArrayEquals(expected.toByteArray(),
      this.protocol.serialize(ServerLoginResultPacket.rejected(LoginRejectionReason.CLIENT_OUTDATED)));
  }

  @Test
  void serverHelloRoundTrips() {
    ServerHelloPacket decoded = this.roundTrip(new ServerHelloPacket(300));

    assertEquals(300, decoded.getProtocolVersion());
  }

  @Test
  void acceptedLoginRoundTrips() {
    ServerLoginResultPacket decoded = this.roundTrip(ServerLoginResultPacket.accepted());

    assertTrue(decoded.isSuccess());
    assertNull(decoded.getReason());
  }

  @ParameterizedTest
  @EnumSource(LoginRejectionReason.class)
  void rejectedLoginRoundTrips(LoginRejectionReason reason) {
    ServerLoginResultPacket decoded = this.roundTrip(ServerLoginResultPacket.rejected(reason));

    assertFalse(decoded.isSuccess());
    assertEquals(reason, decoded.getReason());
  }

  // A newer server may send a reason this client does not know yet; that must not break the handshake.
  @Test
  void unknownRejectionReasonIsReadAsNull() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(2);
    writer.writeBoolean(false);
    writer.writeBoolean(true);
    writer.writeString("SOME_FUTURE_REASON");

    ServerLoginResultPacket decoded = (ServerLoginResultPacket) this.protocol.deserialize(writer.toByteArray());

    assertFalse(decoded.isSuccess());
    assertNull(decoded.getReason());
  }

  @Test
  void rejectionWithoutReasonRoundTrips() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(2);
    writer.writeBoolean(false);
    writer.writeBoolean(false);

    ServerLoginResultPacket decoded = (ServerLoginResultPacket) this.protocol.deserialize(writer.toByteArray());

    assertFalse(decoded.isSuccess());
    assertNull(decoded.getReason());
  }

  @Test
  void clientLoginRoundTrips() {
    ClientLoginPacket decoded = this.roundTrip(new ClientLoginPacket(300));

    assertEquals(300, decoded.getProtocolVersion());
  }

  @Test
  void grantPermissionRoundTrips() {
    GrantPermissionPacket decoded = this.roundTrip(new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));

    assertEquals(CommonPermissions.EXECUTE_MACROS, decoded.getPermission());
  }

  @Test
  void revokePermissionRoundTrips() {
    RevokePermissionPacket decoded = this.roundTrip(new RevokePermissionPacket(CommonPermissions.EXECUTE_MACROS));

    assertEquals(CommonPermissions.EXECUTE_MACROS, decoded.getPermission());
  }

  @ParameterizedTest
  @EnumSource(IntersectionType.class)
  void parkourJoinRoundTrips(IntersectionType intersectionType) {
    Split ladder = new Split(BOX, intersectionType, "Ladder", 600L);
    Split unnamed = new Split(BOX, intersectionType, null, null);
    Split finish = new Split(BOX, intersectionType, null, 1234L);
    ParkourJoinPacket packet = new ParkourJoinPacket(
      "Example Parkour", "Hard", new DoubleVec3(0.5, 64, -3.25), Arrays.asList(ladder, unnamed), finish);

    ParkourJoinPacket decoded = this.roundTrip(packet);

    assertEquals("Example Parkour", decoded.getName());
    assertEquals("Hard", decoded.getDifficulty());
    assertEquals(new DoubleVec3(0.5, 64, -3.25), decoded.getStartPosition());
    assertEquals(Arrays.asList(ladder, unnamed), decoded.getSplits());
    assertEquals(finish, decoded.getFinish());
  }

  @Test
  void parkourJoinWithoutOptionalFieldsRoundTrips() {
    Split finish = new Split(BOX, IntersectionType.INTERSECT, null, null);
    ParkourJoinPacket packet =
      new ParkourJoinPacket("Example Parkour", null, new DoubleVec3(0, 64, 0), Collections.emptyList(), finish);

    ParkourJoinPacket decoded = this.roundTrip(packet);

    assertEquals("Example Parkour", decoded.getName());
    assertNull(decoded.getDifficulty());
    assertEquals(new DoubleVec3(0, 64, 0), decoded.getStartPosition());
    assertEquals(Collections.emptyList(), decoded.getSplits());
    assertEquals(finish, decoded.getFinish());
  }

  @ParameterizedTest
  @EnumSource(LandingBlockMode.class)
  void addLandingBlockRoundTrips(LandingBlockMode mode) {
    UUID id = UUID.randomUUID();

    AddLandingBlockPacket decoded = this.roundTrip(new AddLandingBlockPacket(id, BOX, mode));

    assertEquals(id, decoded.getId());
    assertEquals(BOX, decoded.getBoundingBox());
    assertEquals(mode, decoded.getMode());
  }

  @Test
  void removeLandingBlockRoundTrips() {
    UUID id = UUID.randomUUID();

    RemoveLandingBlockPacket decoded = this.roundTrip(new RemoveLandingBlockPacket(id));

    assertEquals(id, decoded.getId());
  }

  @Test
  void emptyDataIsMalformed() {
    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(new byte[0]));
  }

  @Test
  void unknownPacketIdIsMalformed() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(999);

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(writer.toByteArray()));
  }

  @Test
  void truncatedPacketIsMalformed() {
    byte[] full = this.protocol.serialize(new AddLandingBlockPacket(UUID.randomUUID(), BOX, LandingBlockMode.LAND));

    for (int length = 1; length < full.length; length++) {
      byte[] truncated = new byte[length];
      System.arraycopy(full, 0, truncated, 0, length);
      assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(truncated),
        "truncated to " + length + " bytes");
    }
  }

  // Tolerated so that a later protocol version can append fields to an existing packet.
  @Test
  void trailingBytesAreIgnored() {
    byte[] packet = this.protocol.serialize(new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));
    byte[] withTrailing = new byte[packet.length + 3];
    System.arraycopy(packet, 0, withTrailing, 0, packet.length);

    GrantPermissionPacket decoded = (GrantPermissionPacket) this.protocol.deserialize(withTrailing);

    assertEquals(CommonPermissions.EXECUTE_MACROS, decoded.getPermission());
  }

  @Test
  void trailingBytesAfterEmptyPacketAreIgnored() {
    assertInstanceOf(ParkourLeavePacket.class, this.protocol.deserialize(new byte[]{6, 0}));
  }

  @Test
  void invalidNullableMarkerIsMalformed() {
    byte[] packet = this.protocol.serialize(minimalJoin());
    // The last byte is the personal best's presence marker.
    packet[packet.length - 1] = 2;

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(packet));
  }

  @Test
  void unknownIntersectionTypeIsMalformed() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(5);
    writer.writeString("n");
    for (int i = 0; i < 9; i++) {
      writer.writeDouble(0);
    }
    writer.writeVarInt(99);
    writer.writeBoolean(false);

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(writer.toByteArray()));
  }

  @Test
  void unknownLandingBlockModeIsMalformed() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(7);
    writer.writeUUID(UUID.randomUUID());
    for (int i = 0; i < 6; i++) {
      writer.writeDouble(0);
    }
    writer.writeVarInt(99);

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(writer.toByteArray()));
  }

  @Test
  void packetAtSizeLimitIsSerialized() {
    // id (1) + string length varint (3) + string
    String permission = repeat('x', ParkourProtocol.MAX_PACKET_SIZE - 4);
    assertEquals(ParkourProtocol.MAX_PACKET_SIZE, this.protocol.serialize(new GrantPermissionPacket(permission)).length);
  }

  @Test
  void packetOverSizeLimitIsRejected() {
    String permission = repeat('x', ParkourProtocol.MAX_PACKET_SIZE - 3);
    PacketTooLargeException e = assertThrows(PacketTooLargeException.class,
      () -> this.protocol.serialize(new GrantPermissionPacket(permission)));

    assertEquals(ParkourProtocol.MAX_PACKET_SIZE + 1, e.getSize());
    assertEquals(ParkourProtocol.MAX_PACKET_SIZE, e.getMaxSize());
  }

  @Test
  void unregisteredPacketIsRejected() {
    WirePacket packet = new WirePacket() {
      @Override
      public void read(PacketReader reader) {
      }

      @Override
      public void write(PacketWriter writer) {
      }
    };

    assertThrows(IllegalArgumentException.class, () -> this.protocol.serialize(packet));
  }

  @Test
  void joinWithTooManySplitsIsRejected() {
    Split split = new Split(BOX, IntersectionType.INTERSECT, "split", 1000L);
    ParkourJoinPacket packet = new ParkourJoinPacket("n", null, new DoubleVec3(0, 0, 0),
      Collections.nCopies(1000, split), split);

    assertThrows(PacketTooLargeException.class, () -> this.protocol.serialize(packet));
  }

  // Required fields are checked on construction, so a missing value fails where it was passed in,
  // not later in serialize.
  @Test
  @SuppressWarnings("DataFlowIssue")
  void requiredFieldsRejectNull() {
    DoubleVec3 origin = new DoubleVec3(0, 0, 0);
    Split finish = new Split(BOX, IntersectionType.INTERSECT, null, null);

    assertThrows(NullPointerException.class, () -> new GrantPermissionPacket(null));
    assertThrows(NullPointerException.class, () -> new RevokePermissionPacket(null));
    assertThrows(NullPointerException.class, () -> new RemoveLandingBlockPacket(null));
    assertThrows(NullPointerException.class, () -> new AddLandingBlockPacket(null, BOX, LandingBlockMode.LAND));
    assertThrows(NullPointerException.class, () -> new AddLandingBlockPacket(UUID.randomUUID(), null, LandingBlockMode.LAND));
    assertThrows(NullPointerException.class, () -> new AddLandingBlockPacket(UUID.randomUUID(), BOX, null));
    assertThrows(NullPointerException.class,
      () -> new ParkourJoinPacket(null, null, origin, Collections.emptyList(), finish));
    assertThrows(NullPointerException.class,
      () -> new ParkourJoinPacket("n", null, null, Collections.emptyList(), finish));
    assertThrows(NullPointerException.class, () -> new ParkourJoinPacket("n", null, origin, null, finish));
    assertThrows(NullPointerException.class,
      () -> new ParkourJoinPacket("n", null, origin, Collections.emptyList(), null));
    assertThrows(NullPointerException.class, () -> new BoundingBox(null, origin));
    assertThrows(NullPointerException.class, () -> new BoundingBox(origin, null));
    assertThrows(NullPointerException.class, () -> new Split(null, IntersectionType.INTERSECT, null, null));
    assertThrows(NullPointerException.class, () -> new Split(BOX, null, null, null));
  }

  private static String repeat(char c, int count) {
    char[] chars = new char[count];
    Arrays.fill(chars, c);
    return new String(chars);
  }

  private static ParkourJoinPacket minimalJoin() {
    Split finish = new Split(BOX, IntersectionType.INTERSECT, null, null);
    return new ParkourJoinPacket("n", null, new DoubleVec3(0, 0, 0), Collections.emptyList(), finish);
  }

  private int idOf(WirePacket packet) {
    return new PacketReader(this.protocol.serialize(packet)).readVarInt();
  }

  @SuppressWarnings("unchecked")
  private <P extends WirePacket> P roundTrip(P packet) {
    WirePacket decoded = this.protocol.deserialize(this.protocol.serialize(packet));
    assertEquals(packet.getClass(), decoded.getClass());
    return (P) decoded;
  }
}
