package org.mcpk.protocol.client.forge;

import org.mcpk.protocol.client.common.AbstractClientParkourProtocolService;
import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.core.packet.WirePacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLEventChannel;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import org.apache.logging.log4j.LogManager;
import org.jspecify.annotations.Nullable;

/// Forge 1.8.9 implementation of the client-side Parkour Protocol service.
///
/// This library owns the plugin channel, its receiver, and the login handshake.
/// Consuming mods register their handlers through this facade:
///
/// ```java
/// ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet -> ...);
/// boolean macros = ParkourProtocolService.get().hasPermission(CommonPermissions.EXECUTE_MACROS);
/// ```
///
/// Handlers run on the client thread, like on Fabric.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("unused")
public final class ParkourProtocolService extends AbstractClientParkourProtocolService {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  private final ProtocolLogger logger = new Log4jProtocolLogger(LogManager.getLogger(ParkourProtocolService.class));

  // Set once during mod initialization; FML includes every registered channel in the REGISTER
  // packet it sends on join, which is how the server learns that this client speaks the protocol.
  private @Nullable FMLEventChannel channel;

  /// @return the singleton service instance
  public static ParkourProtocolService get() {
    return INSTANCE;
  }

  static void setup() {
    FMLEventChannel channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(ParkourProtocol.MESSENGER_CHANNEL);
    channel.register(INSTANCE);
    INSTANCE.channel = channel;
    // Disconnects are posted on the Forge bus, not on the channel's own bus.
    MinecraftForge.EVENT_BUS.register(INSTANCE);
  }

  @Override
  protected void dispatch(WirePacket packet) {
    FMLEventChannel current = this.channel;
    if (current == null) {
      throw new IllegalStateException("The parkour protocol mod has not been initialized yet");
    }
    ByteBuf payload = Unpooled.wrappedBuffer(this.protocol.serialize(packet));
    current.sendToServer(new FMLProxyPacket(new PacketBuffer(payload), ParkourProtocol.MESSENGER_CHANNEL));
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  @SubscribeEvent
  public void onClientPacket(FMLNetworkEvent.ClientCustomPacketEvent event) {
    // Fired on the network thread. Copy the bytes right away, since the buffer is released
    // after this event, and handle the packet on the client thread.
    ByteBuf buffer = event.packet.payload();
    byte[] data = new byte[buffer.readableBytes()];
    buffer.readBytes(data);

    Minecraft.getMinecraft().addScheduledTask(() -> {
      try {
        this.handleIncoming(this.protocol.deserialize(data));
      } catch (Exception e) {
        this.logger.error("Failed to handle incoming parkour protocol packet", e);
      }
    });
  }

  @SubscribeEvent
  public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
    // Fired on the network thread: end the session on the client thread, after the packets
    // that arrived before the disconnect, so session listeners run where packet handlers do.
    Minecraft.getMinecraft().addScheduledTask(this::endSession);
  }
}
