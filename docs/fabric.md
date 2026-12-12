# Fabric Client

The `client-fabric` module is a library mod that owns the `parkour:protocol` plugin channel and performs the
[handshake](handshake.md) automatically. Your mod only talks to the `ParkourProtocolService`.

It supports Minecraft 26.1 and newer. Since 26.1, Minecraft is unobfuscated, so the library uses Mojang's
names and needs no remapping. Older versions, which need intermediary mappings, are not supported.

## Setup

The artifacts are on Maven Central:

```gradle
repositories {
  mavenCentral()
}
```

Depend on `client-fabric` and bundle it into your mod jar with `include`. With Loom for unobfuscated
versions (`net.fabricmc.fabric-loom`), it is a normal dependency:

```gradle
dependencies {
  implementation "org.mcpk.protocol:client-fabric:0.1.0"
  include "org.mcpk.protocol:client-fabric:0.1.0"
}
```

Players then only install your mod. If several mods bundle the library, Fabric Loader loads only the newest
version, so they all share one `parkour:protocol` channel.

Declare it as a dependency in your `fabric.mod.json`, too:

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

To find out when a session starts or ends, register a `ClientSessionListener`. Clear whatever you show from the
server's packets, such as the current parkour or its landing blocks, when the session ends:

```java
ParkourProtocolService.get().registerSessionListener(new ClientSessionListener() {
  @Override
  public void onSessionEnd(ClientSession session) {
    currentParkour = null;
    landingBlocks.clear();
  }
});
```

Session listeners run on the client thread, like packet handlers.
