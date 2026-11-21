package org.mcpk.protocol.core.io;

import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.UUID;
import java.util.function.Consumer;

/// Utility class for serializing packet data into a dynamically growing [ByteBuffer],
/// supporting primitives and more complex values.
@SuppressWarnings("unused")
public class PacketWriter {

  private ByteBuffer buffer;

  public PacketWriter() {
    this.buffer = ByteBuffer.allocate(256);
  }

  /// The [PacketWriter] should no longer be used after calling this function.
  public byte[] toByteArray() {
    this.buffer.flip();
    byte[] data = new byte[this.buffer.remaining()];
    this.buffer.get(data);
    return data;
  }

  public void writeVarInt(int value) {
    this.ensureSize(5);
    while ((value & ~0x7F) != 0) {
      this.buffer.put((byte) ((value & 0x7F) | 0x80));
      value >>>= 7;
    }
    this.buffer.put((byte) value);
  }

  /// @throws IllegalArgumentException if the UTF-8 encoded string is longer than [PacketReader#MAX_LENGTH] bytes
  public void writeString(String value) {
    byte[] data = value.getBytes(StandardCharsets.UTF_8);
    if (data.length > PacketReader.MAX_LENGTH) {
      throw new IllegalArgumentException(
        "String is " + data.length + " bytes long, at most " + PacketReader.MAX_LENGTH + " are allowed");
    }
    this.writeVarInt(data.length);
    this.ensureSize(data.length);
    this.buffer.put(data);
  }

  public void writeBoolean(boolean value) {
    this.ensureSize(1);
    this.buffer.put((byte) (value ? 1 : 0));
  }

  public void writeInt(int value) {
    this.ensureSize(4);
    this.buffer.putInt(value);
  }

  public void writeLong(long value) {
    this.ensureSize(8);
    this.buffer.putLong(value);
  }

  public void writeFloat(float value) {
    this.ensureSize(4);
    this.buffer.putFloat(value);
  }

  public void writeDouble(double value) {
    this.ensureSize(8);
    this.buffer.putDouble(value);
  }

  /// @throws IllegalArgumentException if the collection has more than [PacketReader#MAX_LENGTH] elements
  public <T> void writeCollection(Collection<T> collection, Consumer<T> writer) {
    if (collection.size() > PacketReader.MAX_LENGTH) {
      throw new IllegalArgumentException(
        "Collection has " + collection.size() + " elements, at most " + PacketReader.MAX_LENGTH + " are allowed");
    }
    this.writeVarInt(collection.size());
    for (T element : collection) {
      writer.accept(element);
    }
  }

  public <T> void writeNullable(@Nullable T value, Consumer<T> writer) {
    this.writeBoolean(value != null);
    if (value != null) {
      writer.accept(value);
    }
  }

  public void writeUUID(UUID value) {
    this.ensureSize(16);
    this.buffer.putLong(value.getMostSignificantBits());
    this.buffer.putLong(value.getLeastSignificantBits());
  }

  private void ensureSize(int length) {
    int required = this.buffer.position() + length;
    if (required > this.buffer.capacity()) {
      int newCapacity = Math.max(this.buffer.capacity() * 2, required);
      ByteBuffer copy = ByteBuffer.allocate(newCapacity);
      this.buffer.flip();
      copy.put(this.buffer);
      this.buffer = copy;
    }
  }
}
