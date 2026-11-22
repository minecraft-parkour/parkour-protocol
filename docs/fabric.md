# Fabric Client

The `client-fabric` module is a library mod that owns the `parkour:protocol` plugin channel and performs the
[handshake](handshake.md) automatically. Your mod only talks to the `ParkourProtocolService`.

## Setup

Add the Parkour Protocol Maven repository:

```gradle
repositories {
  maven { url "https://minecraft-parkour.github.io/parkour-protocol/" }
}
```

Depend on `client-fabric` as a remapped mod dependency:

```gradle
dependencies {
  modImplementation "org.mcpk.protocol:client-fabric:0.1.0"
}
```

and declare it as a dependency in your `fabric.mod.json`:

```json
"depends": {
  "parkour-protocol": "*"
}
```

## Receiving packets

Register handlers for the [packets](../README.md#packets) you care about. Handlers run on the client thread.

```java
public class YourMod implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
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
