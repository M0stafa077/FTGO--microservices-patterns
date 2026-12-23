package com.ftgo.platform.messaging;

import java.util.List;

public record MessageContracts(List<String> schemaPaths) {
  public MessageContracts {
    schemaPaths = List.copyOf(schemaPaths);
  }
}
