package com.mcpk.protocol.core;

import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import com.mcpk.protocol.core.model.BoundingBox;
import com.mcpk.protocol.core.model.DoubleVec3;
import com.mcpk.protocol.core.model.IntersectionType;
import com.mcpk.protocol.core.model.LandingBlockMode;
import com.mcpk.protocol.core.packet.WirePacket;
import com.mcpk.protocol.core.packet.clientbound.*;
import com.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import com.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import com.mcpk.protocol.core.packet.handshake.ServerLoginPacket;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ParkourProtocolTest {

  private static final BoundingBox BOX = new BoundingBox(new DoubleVec3(10, 64, -10.5), new DoubleVec3(11, 65.5, -9.5));

  private final List<String> warnings = new ArrayList<>();
  private final ParkourProtocol protocol = new ParkourProtocol(new ProtocolLogger() {
    @Override
    public void info(String message) {
    }

    @Override
    public void warn(String message) {
      ParkourProtocolTest.this.warnings.add(message);
    }

    @Override
    public void error(String message, @Nullable Throwable throwable) {
      fail("Unexpected error: " + message);
    }
  });

  // The ids are part of the wire format and documented in the README; changing one breaks compatibility.
  @Test
  void packetsUseTheirDocumentedIds() {
    assertEquals(0, idOf(new ServerHelloPacket()));
    assertEquals(1, idOf(new ClientLoginPacket(ParkourProtocol.VERSION)));
    assertEquals(2, idOf(new ServerLoginPacket()));
    assertEquals(3, idOf(new GrantPermissionPacket("p")));
    assertEquals(4, idOf(new RevokePermissionPacket("p")));
    assertEquals(5, idOf(new ParkourJoinPacket("n", new DoubleVec3(0, 0, 0), BOX, IntersectionType.Intersect, null)));
    assertEquals(6, idOf(new AddLandingBlockPacket(UUID.randomUUID(), BOX, LandingBlockMode.Land)));
    assertEquals(7, idOf(new RemoveLandingBlockPacket(UUID.randomUUID())));
  }

  @Test
  void handshakePacketsHaveTheExpectedBytes() {
    assertArrayEquals(new byte[]{0}, this.protocol.serialize(new ServerHelloPacket()));
    assertArrayEquals(new byte[]{1, 1}, this.protocol.serialize(new ClientLoginPacket(1)));
    assertArrayEquals(new byte[]{2}, this.protocol.serialize(new ServerLoginPacket()));
  }

  @Test
  void serverHelloRoundTrips() {
    assertInstanceOf(ServerHelloPacket.class, this.roundTrip(new ServerHelloPacket()));
  }

  @Test
  void serverLoginRoundTrips() {
    assertInstanceOf(ServerLoginPacket.class, this.roundTrip(new ServerLoginPacket()));
  }

  @Test
  void clientLoginRoundTrips() {
    ClientLoginPacket decoded = this.roundTrip(new ClientLoginPacket(300));

    assertEquals(300, decoded.getProtocolVersion());
  }

  @Test
  void grantPermissionRoundTrips() {
    GrantPermissionPacket decoded = this.roundTrip(new GrantPermissionPacket("EXECUTE_MACROS"));

    assertEquals("EXECUTE_MACROS", decoded.getPermission());
  }

  @Test
  void revokePermissionRoundTrips() {
    RevokePermissionPacket decoded = this.roundTrip(new RevokePermissionPacket("EXECUTE_MACROS"));

    assertEquals("EXECUTE_MACROS", decoded.getPermission());
  }

  @ParameterizedTest
  @EnumSource(IntersectionType.class)
  void parkourJoinRoundTrips(IntersectionType intersectionType) {
    ParkourJoinPacket packet =
      new ParkourJoinPacket("Example Parkour", new DoubleVec3(0.5, 64, -3.25), BOX, intersectionType, 1234L);

    ParkourJoinPacket decoded = this.roundTrip(packet);

    assertEquals("Example Parkour", decoded.getName());
    assertEquals(new DoubleVec3(0.5, 64, -3.25), decoded.getStartPosition());
    assertEquals(BOX, decoded.getFinish());
    assertEquals(intersectionType, decoded.getIntersectionType());
    assertEquals(1234L, decoded.getPersonalBest());
  }

  @Test
  void parkourJoinWithoutPersonalBestRoundTrips() {
    ParkourJoinPacket packet =
      new ParkourJoinPacket("Example Parkour", new DoubleVec3(0, 64, 0), BOX, IntersectionType.Intersect, null);

    ParkourJoinPacket decoded = this.roundTrip(packet);

    assertEquals("Example Parkour", decoded.getName());
    assertEquals(new DoubleVec3(0, 64, 0), decoded.getStartPosition());
    assertEquals(BOX, decoded.getFinish());
    assertEquals(IntersectionType.Intersect, decoded.getIntersectionType());
    assertNull(decoded.getPersonalBest());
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
    byte[] full = this.protocol.serialize(new AddLandingBlockPacket(UUID.randomUUID(), BOX, LandingBlockMode.Land));

    for (int length = 1; length < full.length; length++) {
      byte[] truncated = new byte[length];
      System.arraycopy(full, 0, truncated, 0, length);
      assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(truncated),
        "truncated to " + length + " bytes");
    }
  }

  @Test
  void trailingBytesAreIgnoredWithAWarning() {
    byte[] packet = this.protocol.serialize(new GrantPermissionPacket("EXECUTE_MACROS"));
    byte[] withTrailing = new byte[packet.length + 3];
    System.arraycopy(packet, 0, withTrailing, 0, packet.length);

    GrantPermissionPacket decoded = (GrantPermissionPacket) this.protocol.deserialize(withTrailing);

    assertEquals("EXECUTE_MACROS", decoded.getPermission());
    assertEquals(1, this.warnings.size());
    assertTrue(this.warnings.get(0).contains("3"), this.warnings.get(0));
    assertTrue(this.warnings.get(0).contains("GrantPermissionPacket"), this.warnings.get(0));
  }

  @Test
  void trailingBytesAfterEmptyPacketAreIgnoredWithAWarning() {
    assertInstanceOf(ServerHelloPacket.class, this.protocol.deserialize(new byte[]{0, 0}));
    assertEquals(1, this.warnings.size());
  }

  @Test
  void wellFormedPacketsLogNoWarnings() {
    this.roundTrip(new GrantPermissionPacket("EXECUTE_MACROS"));
    this.roundTrip(new ServerHelloPacket());

    assertEquals(Collections.emptyList(), this.warnings);
  }

  @Test
  void invalidNullableMarkerIsMalformed() {
    byte[] packet = this.protocol.serialize(
      new ParkourJoinPacket("n", new DoubleVec3(0, 0, 0), BOX, IntersectionType.Intersect, null));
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
    writer.writeVarInt(IntersectionType.values().length);
    writer.writeBoolean(false);

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(writer.toByteArray()));
  }

  @Test
  void unknownLandingBlockModeIsMalformed() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(6);
    writer.writeUUID(UUID.randomUUID());
    for (int i = 0; i < 6; i++) {
      writer.writeDouble(0);
    }
    writer.writeVarInt(LandingBlockMode.values().length);

    assertThrows(MalformedPacketException.class, () -> this.protocol.deserialize(writer.toByteArray()));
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
