package org.mcpk.protocol.core.io;

import org.jspecify.annotations.Nullable;

/// An enum that is sent over the wire by an explicit id instead of its ordinal,
/// so reordering or inserting constants does not change the wire format.
///
/// Write values with [PacketWriter#writeEnum] and read them with [PacketReader#readEnum].
/// Ids are part of the protocol: never change or reuse one without bumping
/// [org.mcpk.protocol.core.ParkourProtocol#VERSION].
public interface WireEnum {

  /// The value's id on the wire.
  int getId();

  /// Looks up a constant of the given enum by its wire id.
  ///
  /// @param type the enum class
  /// @param id the wire id
  /// @return the constant with that id, or `null` if there is none
  /// @throws IllegalStateException if two constants of the enum share an id
  static <E extends Enum<E> & WireEnum> @Nullable E byId(Class<E> type, int id) {
    return type.cast(WireEnumLookup.BY_ID.get(type).get(id));
  }
}
