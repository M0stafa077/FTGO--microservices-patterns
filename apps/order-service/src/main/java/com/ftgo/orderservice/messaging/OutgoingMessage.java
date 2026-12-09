package com.ftgo.orderservice.messaging;

import java.util.Map;
import java.util.UUID;

public record OutgoingMessage(
  String topic,
  String key,
  String type,
  Map<String, String> headers,
  Object payload
) {
  public OutgoingMessage {
    headers = Map.copyOf(headers);
  }

  public static OutgoingMessage event(
    String topic,
    String type,
    String aggregateType,
    String aggregateId,
    Object payload
  ) {
    Map<String, String> headers = Map.of(
      HeaderName.AGGREGATE_TYPE.getValue(),
      aggregateType,
      HeaderName.AGGREGATE_ID.getValue(),
      aggregateId
    );
    return new OutgoingMessage(topic, aggregateId, type, headers, payload);
  }

  public static OutgoingMessage command(
    String topic,
    String type,
    String sagaType,
    UUID sagaId,
    String replyTo,
    Object payload
  ) {
    Map<String, String> headers = Map.of(
      HeaderName.SAGA_TYPE.getValue(),
      sagaType,
      HeaderName.SAGA_ID.getValue(),
      sagaId.toString(),
      HeaderName.REPLY_TO.getValue(),
      replyTo
    );
    return new OutgoingMessage(topic, sagaId.toString(), type, headers, payload);
  }
}
