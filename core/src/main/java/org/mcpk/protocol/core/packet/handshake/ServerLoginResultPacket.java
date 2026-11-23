package org.mcpk.protocol.core.packet.handshake;

import org.jspecify.annotations.Nullable;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/// Sent by the server in response to a [ClientLoginPacket], completing the handshake.
///
/// If the login succeeded, this packet starts a protocol session. On receipt, the client discards
/// all state from any previous session. Every other server-to-client packet is only valid within
/// a session, so the server sends this packet before any other.
///
/// If the login was rejected, no session starts and [#getReason] tells the client why.
/// Because a rejection usually means the client speaks a different protocol version,
/// the wire format of this packet must never change between protocol versions.
///
/// Because the server decides when a session begins, a client moved between backend
/// servers behind a proxy is reset as soon as the new backend completes the handshake.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ServerLoginResultPacket implements WirePacket {

  /// Whether the login was accepted and a session started.
  private boolean success;

  /// Why the login was rejected. Always `null` on success. May also be `null` on a rejection,
  /// if the server gave no reason or sent one this client does not know.
  private @Nullable LoginRejectionReason reason;

  private ServerLoginResultPacket(boolean success, @Nullable LoginRejectionReason reason) {
    this.success = success;
    this.reason = reason;
  }

  /// Creates a packet accepting the login, which starts a session.
  public static ServerLoginResultPacket accepted() {
    return new ServerLoginResultPacket(true, null);
  }

  /// Creates a packet rejecting the login.
  ///
  /// @param reason why the login was rejected
  public static ServerLoginResultPacket rejected(LoginRejectionReason reason) {
    return new ServerLoginResultPacket(false, reason);
  }

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeBoolean(this.success);
    writer.writeNullable(this.reason, reason -> writer.writeString(reason.name()));
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.success = reader.readBoolean();
    String name = reader.readNullable(reader::readString);
    this.reason = this.success || name == null ? null : parseReason(name);
  }

  private static @Nullable LoginRejectionReason parseReason(String name) {
    for (LoginRejectionReason reason : LoginRejectionReason.values()) {
      if (reason.name().equals(name)) {
        return reason;
      }
    }
    return null;
  }
}
