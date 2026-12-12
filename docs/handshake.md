# Handshake

The `ServerHelloPacket`, `ClientLoginPacket` and `ServerLoginResultPacket` form the handshake between the client and the server.
The handshake is handled by the libraries themselves: these packets are no `Packet`s, so the sending and handler APIs do not accept them.

1. The client registers the `parkour:protocol` plugin channel via `minecraft:register`, which is how it announces that it speaks the protocol.
   Server platforms such as Bukkit only deliver plugin messages on registered channels, so the server waits for this registration.
2. The server greets the client with a `ServerHelloPacket`, including the protocol version the server speaks.
3. The client answers with a `ClientLoginPacket`, telling the server the protocol version it speaks.
4. The server answers with a `ServerLoginResultPacket`. If it supports that version, the packet's `success` is `true` and a session starts.
   Otherwise `success` is `false`, the `reason` says which side is outdated (`CLIENT_OUTDATED` or `SERVER_OUTDATED`), and the client is treated like one without the protocol.

The `reason` is a `LoginRejectionReason` encoded by its name, so new reasons can be added without breaking older clients,
which read an unknown reason as `null`. Because a rejected client usually speaks a different protocol version,
the handshake packets must keep their IDs and wire format across all protocol versions.

Clients without the protocol never register the channel and never receive anything.
Behind a proxy, the proxy forwards the registration to each backend server, so every backend starts its own handshake.

## Sessions

A session starts when the client receives a successful `ServerLoginResultPacket`. On receipt, the client discards everything from any previous session,
so nothing carries over between servers.

All other server packets are only valid within a session and are dropped by the client otherwise.
A session ends when the client disconnects or the server starts a new handshake.
Clients that can tell when a proxy switches them to another backend also end the session then,
so it does not outlive the switch to a backend without the protocol:

- **Fabric (26.1+):** proxies switch backends through the configuration phase, and the session ends when the next play phase begins.
- **Forge (1.8.9):** BungeeCord switches 1.8 clients with a plain `Respawn`, which the client cannot tell apart from a death or a portal.
  After a switch to a backend without the protocol, the client therefore keeps its session, including its permissions,
  until it disconnects from the proxy or a backend with the protocol starts a new handshake.

Permissions belong to the session: the server discards them when the player quits or logs in again, and the client when the session ends.
