package com.ftgo.orderservice.messaging;

import java.time.Instant;
import java.util.UUID;

record OutboxMessage(
  UUID messageId,
  String topic,
  String partitionKey,
  String type,
  String headers,
  String payload,
  Instant createdAt
) {}
