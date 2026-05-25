package pw.rebux.demo.server;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.common.PacketHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class LoginPacketHandler implements PacketHandler<ClientLoginPacket> {

  @Override
  public void handle(ClientLoginPacket packet, UUID sender) {
    Player player = Bukkit.getPlayer(sender);
    if (player == null) return;

    player.sendMessage(
      Component.text(player.getName(), NamedTextColor.AQUA)
        .appendSpace()
        .append(Component.text("joined using"))
        .appendSpace()
        .append(Component.text(packet.getClientIdentifier(), NamedTextColor.RED))
        .appendSpace()
        .append(Component.text("(%s)".formatted(packet.getProtocolVersion()), NamedTextColor.WHITE))
    );
  }
}
