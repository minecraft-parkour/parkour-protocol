package org.mcpk.protocol.server.common;

import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.ServerboundPacket;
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
  void packetAfterRejectedLoginIsDropped() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION + 1), PLAYER);

    this.service.handleIncoming(new TestPacket(), PLAYER);

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void packetFromAnotherPlayerIsDropped() {
    this.service.handleIncoming(new ClientLoginPacket(ParkourProtocol.VERSION), PLAYER);

    this.service.handleIncoming(new TestPacket(), UUID.randomUUID());

    assertTrue(this.handled.isEmpty());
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
    protected TestPlayer createPlayer(ClientLoginPacket packet, UUID sender) {
      return new TestPlayer(packet.getProtocolVersion(), sender);
    }

    @Override
    protected void callSessionStartEvent(TestPlayer player) {
    }

    @Override
    protected void transmit(UUID recipient, byte[] data) {
    }
  }
}
