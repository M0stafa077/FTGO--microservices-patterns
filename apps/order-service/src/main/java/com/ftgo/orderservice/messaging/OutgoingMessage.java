package com.ftgo.orderservice.messaging;

import java.util.Map;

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
}
