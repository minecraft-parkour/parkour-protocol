package org.mcpk.protocol.core.io;

import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/// Utility class for decoding primitives and more complex values from a [ByteBuffer].
@SuppressWarnings("unused")
public class PacketReader {

  /// The maximum byte length of a string and the maximum number of elements in a collection.
  /// [PacketWriter] refuses to write anything longer, so both sides agree on what is valid.
  public static final int MAX_LENGTH = Short.MAX_VALUE;

  private final ByteBuffer buffer;

  public PacketReader(byte[] data) {
    this.buffer = ByteBuffer.wrap(data);
  }

  /// @throws MalformedPacketException if the varint is too large
  public int readVarInt() {
    int result = 0;
    for (int shift = 0; shift < 32; shift += 7) {
      byte b = this.buffer.get();
      result |= (b & 0x7F) << shift;
      if ((b & 0x80) == 0) return result;
    }
    throw new MalformedPacketException("VarInt is too big");
  }

  /// @throws MalformedPacketException if the string length is out of bounds
  public String readString() {
    int length = this.readVarInt();
    if (length < 0 || length > MAX_LENGTH) {
      throw new MalformedPacketException("String length out of bounds: " + length);
    }
    byte[] data = new byte[length];
    this.buffer.get(data);
    return new String(data, StandardCharsets.UTF_8);
  }

  /// @throws MalformedPacketException if the byte is neither `0` nor `1`
  public boolean readBoolean() {
    byte value = this.buffer.get();
    if (value == 0) return false;
    if (value == 1) return true;
    throw new MalformedPacketException("Invalid boolean: " + value);
  }

  public int readInt() {
    return this.buffer.getInt();
  }

  public long readLong() {
    return this.buffer.getLong();
  }

  public float readFloat() {
    return this.buffer.getFloat();
  }

  public double readDouble() {
    return this.buffer.getDouble();
  }

  /// @throws MalformedPacketException if the list length is out of bounds
  public <T> List<T> readList(Supplier<T> reader) {
    int length = this.readVarInt();
    if (length < 0 || length > MAX_LENGTH) {
      throw new MalformedPacketException("List length out of bounds: " + length);
    }
    List<T> list = new ArrayList<>(length);
    for (int i = 0; i < length; i++) {
      T value = reader.get();
      list.add(value);
    }
    return list;
  }

  /// @throws MalformedPacketException if the set length is out of bounds
  public <T> Set<T> readSet(Supplier<T> reader) {
    int length = this.readVarInt();
    if (length < 0 || length > MAX_LENGTH) {
      throw new MalformedPacketException("Set length out of bounds: " + length);
    }
    Set<T> set = new HashSet<>(this.calculateHashSetCapacity(length));
    for (int i = 0; i < length; i++) {
      set.add(reader.get());
    }
    return set;
  }

  public <T> @Nullable T readNullable(Supplier<T> reader) {
    return this.readBoolean() ? reader.get() : null;
  }

  public UUID readUUID() {
    return new UUID(this.readLong(), this.readLong());
  }

  /// @return the number of bytes that have not been read yet
  public int remaining() {
    return this.buffer.remaining();
  }

  // Java 19+ has HashSet.newHashSet() to handle this
  private int calculateHashSetCapacity(int length) {
    return (int) Math.ceil(length / 0.75F);
  }
}
