package pw.rebux.demo.server;

import com.mcpk.protocol.core.model.DoubleVec3;
import com.mcpk.protocol.core.packet.ParkourJoinPacket;
import com.mcpk.protocol.server.bukkit.ParkourProtocolService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public class JoinCommand implements CommandExecutor {

  @Override
  public boolean onCommand(
    @NonNull CommandSender sender,
    @NonNull Command command,
    @NonNull String label,
    @NonNull String @NonNull [] args
  ) {
    if (!(sender instanceof Player player)) return false;
    if (args.length != 1) return false;

    var location = player.getLocation();
    var startPos = new DoubleVec3(location.getX(), location.getY(), location.getZ());
    var packet = new ParkourJoinPacket(args[0], startPos);

    ParkourProtocolService.get().sendPacket(player.getUniqueId(), packet);

    return true;
  }
}
