package com.mcpk.protocol.core;

import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import com.mcpk.protocol.core.handshake.ClientLoginPacket;
import com.mcpk.protocol.core.handshake.ServerHelloPacket;
import com.mcpk.protocol.core.handshake.ServerLoginPacket;
import com.mcpk.protocol.core.packet.*;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.Constructor;
import java.nio.BufferUnderflowException;
import java.util.*;

/// Maintains the packet registry and handles serialization of outgoing packets
/// and deserialization of incoming byte buffers into [Packet] instances.
public final class ParkourProtocol {

  /// Represents the plugin channel identifier for communication between the client and server.
  public static final String MESSENGER_CHANNEL = "parkour:protocol";
  /// This is intentionally separated from the library version.
  /// A new library release does not necessarily require this value to change, as
  /// long as the protocol itself remains compatible. This value should only be
  /// increased when a protocol-level change makes compatibility checks necessary.
  public static final int VERSION = 1;

  /// Checks whether a peer speaking the given protocol version can communicate with this library.
  /// Currently only the exact same version is supported.
  ///
  /// @param version the protocol version announced by the peer
  /// @return whether the version is supported
  public static boolean isSupportedVersion(int version) {
    return version == VERSION;
  }

  private final Map<Integer, PacketRegistration<?>> byId = new HashMap<>();
  private final Map<Class<? extends WirePacket>, PacketRegistration<?>> byClass = new HashMap<>();

  ParkourProtocol() {
    this.register(0, ServerHelloPacket.class, PacketFlow.S2C);
    this.register(1, ClientLoginPacket.class, PacketFlow.C2S);
    this.register(2, ServerLoginPacket.class, PacketFlow.S2C);
    this.register(3, GrantPermissionPacket.class, PacketFlow.S2C);
    this.register(4, RevokePermissionPacket.class, PacketFlow.S2C);
    this.register(5, ParkourJoinPacket.class, PacketFlow.S2C);
    this.register(6, AddLandingBlockPacket.class, PacketFlow.S2C);
    this.register(7, RemoveLandingBlockPacket.class, PacketFlow.S2C);
  }

  /// Serializes a packet into a byte array ready for transmission.
  /// Writes the packet's registered id as a varint, followed by the packet's own data.
  /// @param packet the packet to serialize
  /// @return the encoded byte array
  public byte[] serialize(WirePacket packet) {
    PacketWriter writer = new PacketWriter();
    int id = this.byClass.get(packet.getClass()).id;
    writer.writeVarInt(id);
    packet.write(writer);
    return writer.toByteArray();
  }

  /// Deserializes a packet from the given reader.
  /// Reads the packet id as a varint, instantiates the corresponding registered
  /// packet type, and populates it by reading the remaining bytes.
  /// @param data the byte array to deserialize
  /// @return the deserialized packet
  /// @throws MalformedPacketException if the packet id is unknown or the data is truncated or invalid
  public WirePacket deserialize(byte[] data) {
    try {
      PacketReader reader = new PacketReader(data);
      int id = reader.readVarInt();

      PacketRegistration<?> registration = this.byId.get(id);
      if (registration == null) {
        throw new MalformedPacketException("Unknown packet id: " + id);
      }

      WirePacket packet = registration.newInstance();
      packet.read(reader);
      return packet;
    } catch (BufferUnderflowException e) {
      throw new MalformedPacketException("Packet data is truncated");
    }
  }

  public PacketFlow getExpectedFlow(Class<? extends WirePacket> packetClass) {
    return this.byClass.get(packetClass).flow;
  }

  private <P extends WirePacket> void register(int id, Class<P> packetClass, PacketFlow flow) {
    PacketRegistration<P> registration = new PacketRegistration<>(id, packetClass, flow);
    this.byId.put(id, registration);
    this.byClass.put(packetClass, registration);
  }

  @RequiredArgsConstructor
  private static class PacketRegistration<P extends WirePacket> {

    private final int id;
    private final Class<P> packetClass;
    private final PacketFlow flow;

    P newInstance() {
      try {
        Constructor<P> constructor = packetClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
      } catch (Exception e) {
        throw new RuntimeException("Failed to instantiate packet " + packetClass.getSimpleName(), e);
      }
    }
  }
}
