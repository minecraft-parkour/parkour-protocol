package com.mcpk.protocol.server.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

@SuppressWarnings("unused")
public class ParkourDataPlugin extends JavaPlugin {

  @Override
  public void onEnable() {
    ParkourProtocolService.init(this);
  }
}
