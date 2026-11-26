package org.mcpk.protocol.core;

import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.mcpk.protocol.core.exception.PacketTooLargeException;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.clientbound.*;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;
import org.mcpk.protocol.core.packet.*;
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
  /// The largest serialized packet in bytes, including the packet id.
  /// Bukkit refuses plugin messages over 32766 bytes (`Messenger.MAX_MESSAGE_SIZE` in 1.8.8), and
  /// vanilla servers and Minestom refuse serverbound ones over 32767, so every packet must fit both.
  public static final int MAX_PACKET_SIZE = 32766;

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
    this.register(0, ServerHelloPacket.class);
    this.register(1, ClientLoginPacket.class);
    this.register(2, ServerLoginResultPacket.class);
    this.register(3, GrantPermissionPacket.class);
    this.register(4, RevokePermissionPacket.class);
    this.register(5, ParkourJoinPacket.class);
    this.register(6, ParkourLeavePacket.class);
    this.register(7, AddLandingBlockPacket.class);
    this.register(8, RemoveLandingBlockPacket.class);
  }

  /// Serializes a packet into a byte array ready for transmission.
  /// Writes the packet's registered id as a varint, followed by the packet's own data.
  /// @param packet the packet to serialize
  /// @return the encoded byte array
  /// @throws IllegalArgumentException if the packet's class is not a registered packet type
  /// @throws PacketTooLargeException if the encoded packet is longer than [#MAX_PACKET_SIZE] bytes
  public byte[] serialize(WirePacket packet) {
    PacketRegistration<?> registration = this.byClass.get(packet.getClass());
    if (registration == null) {
      throw new IllegalArgumentException("Unregistered packet type: " + packet.getClass().getName());
    }
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(registration.id);
    packet.write(writer);
    byte[] data = writer.toByteArray();
    if (data.length > MAX_PACKET_SIZE) {
      throw new PacketTooLargeException(packet.getClass().getSimpleName(), data.length, MAX_PACKET_SIZE);
    }
    return data;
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

  private <P extends WirePacket> void register(int id, Class<P> packetClass) {
    PacketRegistration<P> registration = new PacketRegistration<>(id, packetClass);
    this.byId.put(id, registration);
    this.byClass.put(packetClass, registration);
  }

  @RequiredArgsConstructor
  private static class PacketRegistration<P extends WirePacket> {

    private final int id;
    private final Class<P> packetClass;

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
