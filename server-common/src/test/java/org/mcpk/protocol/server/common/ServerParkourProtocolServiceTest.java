package org.mcpk.protocol.server.common;

import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.packet.ServerboundPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourLeavePacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerParkourProtocolServiceTest {

  private static final UUID PLAYER = UUID.randomUUID();

  private TestService service;
  private List<UUID> handled;

  @BeforeEach
  void setUp() {
    this.service = new TestService();
    this.handled = new ArrayList<>();
    this.service.registerHandler(TestPacket.class, (packet, sender) -> this.handled.add(sender));
  }

  @Test
  void packetWithinSessionReachesHandlers() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    this.service.handleIncoming(new TestPacket(), PLAYER);

    assertEquals(Collections.singletonList(PLAYER), this.handled);
  }

  @Test
  void packetWithoutSessionIsDropped() {
    this.service.handleIncoming(new TestPacket(), PLAYER);

    assertTrue(this.handled.isEmpty());
    assertEquals(1, this.service.warnings.size());
    assertTrue(this.service.warnings.get(0).contains("outside of a session"));
  }

  @Test
  void packetAfterQuitIsDropped() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);
    this.service.onPlayerQuit(PLAYER);

    this.service.handleIncoming(new TestPacket(), PLAYER);

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void quitDuringLoginLeavesNoSession() {
    // The quit arrives on another thread after createPlayer saw the player online.
    this.service.onCreatePlayer = () -> {
      this.service.online = false;
      this.service.onPlayerQuit(PLAYER);
    };

    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    assertNull(this.service.getPlayer(PLAYER));
    assertTrue(this.service.transmitted.isEmpty());
  }

  @Test
  void packetAfterRejectedLoginIsDropped() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION + 1), PLAYER);

    this.service.handleIncoming(new TestPacket(), PLAYER);

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void supportedVersionIsAccepted() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    PacketReader result = this.service.lastLoginResult();
    assertTrue(result.readBoolean());
    assertNull(result.readNullable(result::readString));
  }

  @Test
  void olderClientIsRejectedAsClientOutdated() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION - 1), PLAYER);

    PacketReader result = this.service.lastLoginResult();
    assertFalse(result.readBoolean());
    assertEquals(LoginRejectionReason.CLIENT_OUTDATED.name(), result.readNullable(result::readString));
  }

  @Test
  void newerClientIsRejectedAsServerOutdated() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION + 1), PLAYER);

    PacketReader result = this.service.lastLoginResult();
    assertFalse(result.readBoolean());
    assertEquals(LoginRejectionReason.SERVER_OUTDATED.name(), result.readNullable(result::readString));
  }

  @Test
  void packetFromAnotherPlayerIsDropped() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    this.service.handleIncoming(new TestPacket(), UUID.randomUUID());

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void sessionStartsWithDefaultPermissions() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    TestPlayer player = this.service.getPlayer(PLAYER);
    assertNotNull(player);
    assertEquals(CommonPermissions.DEFAULTS, player.getPermissions());
    assertTrue(player.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    assertFalse(player.hasPermission(CommonPermissions.EXECUTE_MACROS));
  }

  @Test
  void defaultPermissionCanBeRevoked() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);
    int sent = this.service.transmitted.size();

    assertTrue(this.service.revokePermission(PLAYER, CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertFalse(this.service.getPlayer(PLAYER).hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    assertEquals(sent + 1, this.service.transmitted.size());
    PacketReader revoke = new PacketReader(this.service.transmitted.get(sent));
    assertEquals(4, revoke.readVarInt());
    assertEquals(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS, revoke.readString());
  }

  @Test
  void grantingDefaultPermissionSendsNothing() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);
    int sent = this.service.transmitted.size();

    assertFalse(this.service.grantPermission(PLAYER, CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertEquals(sent, this.service.transmitted.size());
  }

  @Test
  void grantedPermissionIsHeldAndSent() {
    this.login();
    int sent = this.service.transmitted.size();

    assertTrue(this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS));

    assertTrue(this.service.getPlayer(PLAYER).hasPermission(CommonPermissions.EXECUTE_MACROS));
    assertEquals(sent + 1, this.service.transmitted.size());
    PacketReader grant = new PacketReader(this.service.transmitted.get(sent));
    assertEquals(3, grant.readVarInt());
    assertEquals(CommonPermissions.EXECUTE_MACROS, grant.readString());
  }

  @Test
  void grantingHeldPermissionAgainSendsNothing() {
    this.login();
    this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS);
    int sent = this.service.transmitted.size();

    assertFalse(this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS));

    assertEquals(sent, this.service.transmitted.size());
  }

  @Test
  void grantedPermissionCanBeRevoked() {
    this.login();
    this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS);
    int sent = this.service.transmitted.size();

    assertTrue(this.service.revokePermission(PLAYER, CommonPermissions.EXECUTE_MACROS));

    assertFalse(this.service.getPlayer(PLAYER).hasPermission(CommonPermissions.EXECUTE_MACROS));
    assertEquals(sent + 1, this.service.transmitted.size());
    PacketReader revoke = new PacketReader(this.service.transmitted.get(sent));
    assertEquals(4, revoke.readVarInt());
    assertEquals(CommonPermissions.EXECUTE_MACROS, revoke.readString());
  }

  @Test
  void revokingUnheldPermissionSendsNothing() {
    this.login();
    int sent = this.service.transmitted.size();

    assertFalse(this.service.revokePermission(PLAYER, CommonPermissions.EXECUTE_MACROS));

    assertEquals(sent, this.service.transmitted.size());
  }

  @Test
  void grantAndRevokeWithoutSessionDoNothing() {
    assertFalse(this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS));
    assertFalse(this.service.revokePermission(PLAYER, CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertTrue(this.service.transmitted.isEmpty());
  }

  @Test
  void sendingGrantPacketTracksPermission() {
    this.login();
    int sent = this.service.transmitted.size();

    this.service.sendPacket(PLAYER, new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));
    this.service.sendPacket(PLAYER, new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));

    assertTrue(this.service.getPlayer(PLAYER).hasPermission(CommonPermissions.EXECUTE_MACROS));
    assertEquals(sent + 1, this.service.transmitted.size());
  }

  @Test
  void sendingRevokePacketTracksPermission() {
    this.login();
    int sent = this.service.transmitted.size();

    this.service.sendPacket(PLAYER, new RevokePermissionPacket(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    this.service.sendPacket(PLAYER, new RevokePermissionPacket(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertFalse(this.service.getPlayer(PLAYER).hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    assertEquals(sent + 1, this.service.transmitted.size());
  }

  @Test
  void reLoginResetsPermissionsToDefaults() {
    this.login();
    TestPlayer previous = this.service.getPlayer(PLAYER);
    this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS);
    this.service.revokePermission(PLAYER, CommonPermissions.HIGHLIGHT_LANDING_BLOCKS);

    this.login();

    TestPlayer player = this.service.getPlayer(PLAYER);
    assertNotNull(player);
    assertNotSame(previous, player);
    assertEquals(CommonPermissions.DEFAULTS, player.getPermissions());
  }

  @Test
  void rejectedReLoginEndsSessionAndItsPermissions() {
    this.login();
    this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS);

    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION + 1), PLAYER);

    assertNull(this.service.getPlayer(PLAYER));
    assertFalse(this.service.grantPermission(PLAYER, CommonPermissions.EXECUTE_MACROS));
  }

  @Test
  void sendPacketReachesPlayerWithSession() {
    this.login();
    int sent = this.service.transmitted.size();

    this.service.sendPacket(PLAYER, new ParkourLeavePacket());

    assertEquals(sent + 1, this.service.transmitted.size());
    assertEquals(6, new PacketReader(this.service.transmitted.get(sent)).readVarInt());
  }

  @Test
  void sendPacketSkipsPlayerWithoutSession() {
    this.service.sendPacket(PLAYER, new ParkourLeavePacket());
    this.service.sendPacket(PLAYER, new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));
    this.service.sendPacket(PLAYER, new RevokePermissionPacket(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertTrue(this.service.transmitted.isEmpty());
  }

  @Test
  void sendPacketSkipsPlayerAfterQuit() {
    this.login();
    this.service.onPlayerQuit(PLAYER);
    int sent = this.service.transmitted.size();

    this.service.sendPacket(PLAYER, new ParkourLeavePacket());

    assertEquals(sent, this.service.transmitted.size());
  }

  @Test
  void sendPacketSkipsPlayerWithRejectedLogin() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION - 1), PLAYER);
    int sent = this.service.transmitted.size();

    this.service.sendPacket(PLAYER, new ParkourLeavePacket());

    assertEquals(sent, this.service.transmitted.size());
  }

  private void login() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);
  }

  /// A serverbound packet for the tests; the protocol does not define any yet.
  private static final class TestPacket implements ServerboundPacket {

    @Override
    public void read(PacketReader reader) {
    }

    @Override
    public void write(PacketWriter writer) {
    }
  }

  private static final class TestPlayer extends AbstractParkourPlayer<Object> {

    TestPlayer(int protocolVersion, UUID uuid) {
      super(new Object(), protocolVersion, uuid);
    }
  }

  private static final class TestService extends AbstractServerParkourProtocolService<TestPlayer> {

    final List<String> warnings = new ArrayList<>();
    final List<byte[]> transmitted = new ArrayList<>();
    boolean online = true;
    Runnable onCreatePlayer = () -> {};

    /// @return a reader positioned after the id of the last transmitted login result
    PacketReader lastLoginResult() {
      assertFalse(this.transmitted.isEmpty(), "nothing was transmitted");
      PacketReader reader = new PacketReader(this.transmitted.get(this.transmitted.size() - 1));
      assertEquals(2, reader.readVarInt(), "last packet is not a login result");
      return reader;
    }

    @Override
    protected ProtocolLogger logger() {
      return new ProtocolLogger() {
        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message) {
          TestService.this.warnings.add(message);
        }

        @Override
        public void error(String message, @Nullable Throwable throwable) {
          fail(message, throwable);
        }
      };
    }

    @Override
    protected TestPlayer createPlayer(UUID uuid, int protocolVersion) {
      TestPlayer player = new TestPlayer(protocolVersion, uuid);
      this.onCreatePlayer.run();
      return player;
    }

    @Override
    protected boolean isOnline(TestPlayer player) {
      return this.online;
    }

    @Override
    protected void callSessionStartEvent(TestPlayer player) {
    }

    @Override
    protected void transmit(UUID recipient, byte[] data) {
      this.transmitted.add(data);
    }
  }
}
