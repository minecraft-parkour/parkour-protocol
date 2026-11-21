# Forge Client (1.8.9)

The `client-forge` module is a library mod that owns the `parkour:protocol` plugin channel and performs the
[handshake](handshake.md) automatically. Your mod only talks to the `ParkourProtocolService`.

Since Forge 1.8.9 has no jar-in-jar, the `client-forge` jar bundles `core` and `client-common`.

## Setup

Add the Parkour Protocol Maven repository:

```gradle
repositories {
  maven { url "https://minecraft-parkour.github.io/parkour-protocol/" }
}
```

Depend on `client-forge` as a remapped mod dependency (e.g. with [Essential Loom](https://github.com/EssentialGG/architectury-loom)):

```gradle
dependencies {
  modImplementation "com.mcpk.protocol:client-forge:0.1.0"
}
```

and declare it as a dependency in your `@Mod` annotation, so it initializes before your mod:

```java
@Mod(modid = "yourmod", dependencies = "required-after:parkour-protocol")
public class YourMod {
  // ...
}
```

## Receiving packets

Register handlers for the [packets](../README.md#packets) you care about. Handlers run on the client thread.

```java
@Mod(modid = "yourmod", dependencies = "required-after:parkour-protocol")
public class YourMod {

  @Mod.EventHandler
  public void onInit(FMLInitializationEvent event) {
    ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet ->
      LOGGER.info("Joined parkour {}", packet.getName()));
  }
}
```

## Sending packets

Sending a packet to the server works the same way from anywhere in your mod:

```java
ParkourProtocolService.get().sendPacket(packet);
```

## Sessions and permissions

Everything the server tells the client lives in a [session](handshake.md#sessions), which the library manages for you,
so nothing carries over between servers. Query permissions from the current session instead of tracking them yourself:

```java
if (ParkourProtocolService.get().hasPermission(CommonPermissions.EXECUTE_MACROS)) {
  // ...
}
```
