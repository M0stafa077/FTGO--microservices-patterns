package com.ftgo.orderservice.messaging;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record IncomingReply(
  UUID messageId,
  String type,
  String correlationId,
  String sagaType,
  UUID sagaId,
  UUID inReplyTo,
  ReplyOutcome outcome,
  JsonNode payload
) {}
