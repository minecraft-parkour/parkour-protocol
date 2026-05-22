# Parkour Protocol

The standardized protocol for minecraft parkour servers and client mods.

## Philosophy

Parkour lives on many Minecraft servers, and many client-side mods exist to enhance the experience — timers, splits, visualizers, you name it.
Currently players set start and end positions by hand, reconfigure finish boxes whenever they switch servers, and re-do the same setup every time.
The server already knows what the parkour is; the client just has no standard way to ask.

Parkour Protocol is a small, standalone library that defines a common language between parkour servers and parkour-aware clients.
A server that speaks it can advertise the active parkour — its name, difficulty, start, end, checkpoints, landing blocks, or whatever else is relevant — and any client that speaks it can receive that information and do with it whatever it likes.

## Project Structure
- `core`: Shared code between client and server
- `server-common`: Server specific implementations
  - `server-bukkit`: Bukkit Plugin API
  - `server-minestom`: Minestom Server API
- `client-common`: Client specific implementations
  - `client-fabric`: Fabric Client API Mod
  - `client-forge`: Forge Client API Mod
- _(`demo-client`: Example fabric client integration, planned to be removed from this project)_
- _(`demo-server`: Example paper server integration, planned to be removed from this project)_

## Packets

Communication between client and server is done through packets. The packets are sent in the form of byte buffers.
Each packet consists of a unique identifier and its data.

The `ClientLoginPacket` acts as an initial handshake between the client and the server.
It tells the server about the client's name and protocol version.
After that, the server may send packets to the client.

| ID | Name              | Data                                             | Flow |
|----|-------------------|--------------------------------------------------|------|
| 0  | ClientLoginPacket | `clientIdentifier: String, protocolVersion: Int` | C2S  |
| 1  | ParkourJoinPacket | `name: String`                                   | S2C  |

## Contributing

The protocol is meant to grow with the people who use it.
If you maintain a parkour server or a parkour-related client mod and something is missing – a packet, a field, or a platform – open an issue or a pull request.
