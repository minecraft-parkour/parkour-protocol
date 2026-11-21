package com.mcpk.protocol.core.io;

import com.mcpk.protocol.core.exception.MalformedPacketException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.BufferUnderflowException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class PacketIoTest {

  @ParameterizedTest
  @ValueSource(ints = {0, 1, 127, 128, 255, 16383, 16384, 2097151, 2097152, Integer.MAX_VALUE, -1, Integer.MIN_VALUE})
  void varIntRoundTrips(int value) {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(value);
    PacketReader reader = new PacketReader(writer.toByteArray());

    assertEquals(value, reader.readVarInt());
  }

  @Test
  void varIntUsesMinimalEncoding() {
    assertArrayEquals(new byte[]{0x00}, varInt(0));
    assertArrayEquals(new byte[]{0x7F}, varInt(127));
    assertArrayEquals(new byte[]{(byte) 0x80, 0x01}, varInt(128));
    assertArrayEquals(new byte[]{(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x07}, varInt(Integer.MAX_VALUE));
    assertArrayEquals(new byte[]{(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x0F}, varInt(-1));
  }

  @Test
  void varIntLongerThanFiveBytesIsRejected() {
    byte[] data = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x01};

    assertThrows(MalformedPacketException.class, () -> new PacketReader(data).readVarInt());
  }

  @Test
  void truncatedVarIntUnderflows() {
    byte[] data = {(byte) 0x80};

    assertThrows(BufferUnderflowException.class, () -> new PacketReader(data).readVarInt());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "a", "Example Parkour", "Größe", "日本語", "🏃 emoji"})
  void stringRoundTrips(String value) {
    PacketWriter writer = new PacketWriter();
    writer.writeString(value);
    PacketReader reader = new PacketReader(writer.toByteArray());

    assertEquals(value, reader.readString());
  }

  @Test
  void stringIsPrefixedWithItsUtf8ByteLength() {
    PacketWriter writer = new PacketWriter();
    writer.writeString("ä");

    assertArrayEquals(new byte[]{0x02, (byte) 0xC3, (byte) 0xA4}, writer.toByteArray());
  }

  @Test
  void stringAtMaximumLengthIsAccepted() {
    String value = repeat('x', Short.MAX_VALUE);
    PacketWriter writer = new PacketWriter();
    writer.writeString(value);

    assertEquals(value, new PacketReader(writer.toByteArray()).readString());
  }

  @Test
  void stringLongerThanMaximumIsRejected() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(Short.MAX_VALUE + 1);

    assertThrows(MalformedPacketException.class, () -> new PacketReader(writer.toByteArray()).readString());
  }

  @Test
  void writerRefusesStringLongerThanMaximum() {
    PacketWriter writer = new PacketWriter();

    assertThrows(IllegalArgumentException.class, () -> writer.writeString(repeat('x', PacketReader.MAX_LENGTH + 1)));
  }

  @Test
  void writerLimitCountsUtf8BytesNotChars() {
    // 'ä' is two bytes in UTF-8, so this string is within the char limit but over the byte limit.
    String value = repeat('ä', PacketReader.MAX_LENGTH / 2 + 1);
    PacketWriter writer = new PacketWriter();

    assertThrows(IllegalArgumentException.class, () -> writer.writeString(value));
  }

  @Test
  void writerRefusesCollectionLargerThanMaximum() {
    List<Integer> value = Collections.nCopies(PacketReader.MAX_LENGTH + 1, 0);
    PacketWriter writer = new PacketWriter();

    assertThrows(IllegalArgumentException.class, () -> writer.writeCollection(value, writer::writeVarInt));
  }

  @Test
  void collectionAtMaximumSizeRoundTrips() {
    List<Integer> value = Collections.nCopies(PacketReader.MAX_LENGTH, 1);
    PacketWriter writer = new PacketWriter();
    writer.writeCollection(value, writer::writeVarInt);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(value, reader.readList(reader::readVarInt));
  }

  @Test
  void negativeStringLengthIsRejected() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(-1);

    assertThrows(MalformedPacketException.class, () -> new PacketReader(writer.toByteArray()).readString());
  }

  @Test
  void truncatedStringUnderflows() {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(5);
    writer.writeBoolean(true);

    assertThrows(BufferUnderflowException.class, () -> new PacketReader(writer.toByteArray()).readString());
  }

  @Test
  void primitivesRoundTrip() {
    PacketWriter writer = new PacketWriter();
    writer.writeBoolean(true);
    writer.writeBoolean(false);
    writer.writeInt(Integer.MIN_VALUE);
    writer.writeInt(42);
    writer.writeLong(Long.MAX_VALUE);
    writer.writeLong(-1L);
    writer.writeFloat(3.25F);
    writer.writeFloat(Float.NaN);
    writer.writeDouble(-0.0);
    writer.writeDouble(Double.NEGATIVE_INFINITY);
    writer.writeDouble(64.5);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertTrue(reader.readBoolean());
    assertFalse(reader.readBoolean());
    assertEquals(Integer.MIN_VALUE, reader.readInt());
    assertEquals(42, reader.readInt());
    assertEquals(Long.MAX_VALUE, reader.readLong());
    assertEquals(-1L, reader.readLong());
    assertEquals(3.25F, reader.readFloat());
    assertTrue(Float.isNaN(reader.readFloat()));
    assertEquals(Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(reader.readDouble()));
    assertEquals(Double.NEGATIVE_INFINITY, reader.readDouble());
    assertEquals(64.5, reader.readDouble());
  }

  @ParameterizedTest
  @ValueSource(bytes = {2, -1, 0x7F})
  void booleanOtherThanZeroOrOneIsRejected(byte value) {
    assertThrows(MalformedPacketException.class, () -> new PacketReader(new byte[]{value}).readBoolean());
  }

  @Test
  void remainingCountsUnreadBytes() {
    PacketReader reader = new PacketReader(new byte[]{0, 0, 0, 1, 9});

    assertEquals(5, reader.remaining());
    reader.readInt();
    assertEquals(1, reader.remaining());
  }

  @Test
  void numbersAreBigEndian() {
    PacketWriter writer = new PacketWriter();
    writer.writeInt(0x01020304);

    assertArrayEquals(new byte[]{1, 2, 3, 4}, writer.toByteArray());
  }

  @Test
  void uuidRoundTrips() {
    UUID value = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    PacketWriter writer = new PacketWriter();
    writer.writeUUID(value);
    byte[] data = writer.toByteArray();

    assertEquals(16, data.length);
    assertEquals(value, new PacketReader(data).readUUID());
  }

  @Test
  void nullableRoundTrips() {
    PacketWriter writer = new PacketWriter();
    writer.writeNullable(7L, writer::writeLong);
    writer.writeNullable(null, writer::writeLong);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(7L, reader.readNullable(reader::readLong));
    assertNull(reader.readNullable(reader::readLong));
  }

  @Test
  void absentNullableIsASingleByte() {
    PacketWriter writer = new PacketWriter();
    writer.writeNullable(null, writer::writeLong);

    assertArrayEquals(new byte[]{0}, writer.toByteArray());
  }

  @Test
  void listRoundTripsInOrder() {
    List<String> value = Arrays.asList("c", "a", "b", "a");
    PacketWriter writer = new PacketWriter();
    writer.writeCollection(value, writer::writeString);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(value, reader.readList(reader::readString));
  }

  @Test
  void emptyListRoundTrips() {
    PacketWriter writer = new PacketWriter();
    writer.writeCollection(Collections.<Integer>emptyList(), writer::writeInt);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(Collections.emptyList(), reader.readList(reader::readInt));
  }

  @Test
  void setRoundTrips() {
    Set<Integer> value = new HashSet<>(Arrays.asList(1, 2, 3, 100_000));
    PacketWriter writer = new PacketWriter();
    writer.writeCollection(value, writer::writeVarInt);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(value, reader.readSet(reader::readVarInt));
  }

  @Test
  void collectionLengthOutOfBoundsIsRejected() {
    PacketWriter tooLong = new PacketWriter();
    tooLong.writeVarInt(Short.MAX_VALUE + 1);
    PacketWriter negative = new PacketWriter();
    negative.writeVarInt(-1);

    PacketReader listReader = new PacketReader(tooLong.toByteArray());
    assertThrows(MalformedPacketException.class, () -> listReader.readList(listReader::readInt));
    PacketReader setReader = new PacketReader(negative.toByteArray());
    assertThrows(MalformedPacketException.class, () -> setReader.readSet(setReader::readInt));
  }

  @Test
  void writerGrowsBeyondItsInitialCapacity() {
    PacketWriter writer = new PacketWriter();
    for (long i = 0; i < 1000; i++) {
      writer.writeLong(i);
    }
    byte[] data = writer.toByteArray();

    assertEquals(8000, data.length);
    PacketReader reader = new PacketReader(data);
    for (long i = 0; i < 1000; i++) {
      assertEquals(i, reader.readLong());
    }
  }

  @Test
  void writerGrowsForASingleLargeValue() {
    String value = repeat('y', 10_000);
    PacketWriter writer = new PacketWriter();
    writer.writeInt(1);
    writer.writeString(value);

    PacketReader reader = new PacketReader(writer.toByteArray());
    assertEquals(1, reader.readInt());
    assertEquals(value, reader.readString());
  }

  @Test
  void emptyWriterProducesNoBytes() {
    assertEquals(0, new PacketWriter().toByteArray().length);
  }

  private static byte[] varInt(int value) {
    PacketWriter writer = new PacketWriter();
    writer.writeVarInt(value);
    return writer.toByteArray();
  }

  private static String repeat(char c, int count) {
    char[] chars = new char[count];
    Arrays.fill(chars, c);
    return new String(chars);
  }
}
