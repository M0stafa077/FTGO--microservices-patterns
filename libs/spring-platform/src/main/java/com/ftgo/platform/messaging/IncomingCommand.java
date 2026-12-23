package com.ftgo.platform.messaging;

import java.util.UUID;

public record IncomingCommand<T>(
  UUID messageId,
  String type,
  String correlationId,
  String replyTo,
  String sagaType,
  UUID sagaId,
  T payload
) {}
