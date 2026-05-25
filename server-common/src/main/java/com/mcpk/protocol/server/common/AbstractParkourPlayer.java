package com.mcpk.protocol.server.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public abstract class AbstractParkourPlayer<T> {

  private final T playerObject;
  private final int protocolVersion;
  private final UUID uuid;
}
