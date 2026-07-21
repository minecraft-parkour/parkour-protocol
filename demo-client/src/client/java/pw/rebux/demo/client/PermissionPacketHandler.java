package pw.rebux.demo.client;

import com.mcpk.protocol.client.common.PacketHandler;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class PermissionPacketHandler implements PacketHandler<GrantPermissionPacket> {

  @Override
  public void handle(GrantPermissionPacket packet) {
    assert Minecraft.getInstance().player != null;
    Minecraft.getInstance().player.displayClientMessage(
      Component.literal("Mod 1: Granted permission: ")
        .append(Component.literal(packet.getPermission())),
      false
    );
  }
}
