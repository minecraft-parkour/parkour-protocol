package org.mcpk.protocol.core.io;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/// Caches each [WireEnum]'s id-to-constant map.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class WireEnumLookup {

  static final ClassValue<Map<Integer, Object>> BY_ID = new ClassValue<Map<Integer, Object>>() {
    @Override
    protected Map<Integer, Object> computeValue(Class<?> type) {
      Map<Integer, Object> byId = new HashMap<>();
      for (Object constant : type.getEnumConstants()) {
        WireEnum value = (WireEnum) constant;
        Object previous = byId.put(value.getId(), value);
        if (previous != null) {
          throw new IllegalStateException(type.getName() + "." + previous + " and " + value + " share wire id " + value.getId());
        }
      }
      return byId;
    }
  };
}
