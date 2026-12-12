# Forge Client (1.8.9)

The `client-forge` module is a library mod that owns the `parkour:protocol` plugin channel and performs the
[handshake](handshake.md) automatically. Your mod only talks to the `ParkourProtocolService`.

## Installing for players

Unlike on Fabric, your mod cannot bundle the library. Forge 1.8.9 has no jar-in-jar, so the library is a
separate mod that players install next to yours:

```
mods/
├── client-forge-0.1.0.jar   ← the library (mod id parkour-protocol)
└── yourmod.jar
```

The `client-forge` jar already contains `core` and `client-common`, so this one jar is all players need.
Several mods that use the protocol share it.

Do not shade `client-forge` into your mod jar. If two mods did that, Forge would find the
`parkour-protocol` mod twice and refuse to start. Link to the library in your mod's install instructions instead.

## Setup

The artifacts are on Maven Central:

```gradle
repositories {
  mavenCentral()
}
```

Depend on `client-forge` as a remapped mod dependency (e.g. with [Essential Loom](https://github.com/EssentialGG/architectury-loom)):

```gradle
dependencies {
  modImplementation "org.mcpk.protocol:client-forge:0.1.0"
}
```

and declare it as a dependency in your `@Mod` annotation. Then the library initializes before your mod,
and Forge tells players to install the library if it is missing:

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

> [!NOTE]
> Behind BungeeCord, a switch to a backend without the protocol does not end the session: a 1.8 client cannot tell
> the switch apart from a respawn. The session ends when the player disconnects from the proxy, or is replaced once
> they reach a backend with the protocol. See [Sessions](handshake.md#sessions).
