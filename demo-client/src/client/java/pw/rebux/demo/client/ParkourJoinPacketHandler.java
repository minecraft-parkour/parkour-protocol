package pw.rebux.demo.client;

import com.mcpk.protocol.client.common.PacketHandler;
import com.mcpk.protocol.core.packet.ParkourJoinPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class ParkourJoinPacketHandler implements PacketHandler<ParkourJoinPacket> {

  @Override
  public void handle(ParkourJoinPacket packet) {
    assert Minecraft.getInstance().player != null;
    Minecraft.getInstance().player.displayClientMessage(
      Component.literal("Joined parkour on the server: ")
        .append(Component.literal(packet.getName())),
      false
    );
  }
}
