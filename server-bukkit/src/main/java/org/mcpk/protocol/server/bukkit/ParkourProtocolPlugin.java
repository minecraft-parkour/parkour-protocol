package org.mcpk.protocol.server.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

@SuppressWarnings("unused")
public class ParkourProtocolPlugin extends JavaPlugin {

  @Override
  public void onEnable() {
    ParkourProtocolService.enable(this);
  }

  @Override
  public void onDisable() {
    ParkourProtocolService.disable();
  }
}
