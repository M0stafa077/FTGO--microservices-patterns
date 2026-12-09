package com.ftgo.orderservice.messaging;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum HeaderName {
  MESSAGE_ID("messageId"),
  TYPE("type"),
  TIMESTAMP("timestamp"),
  CORRELATION_ID("correlationId"),
  AGGREGATE_TYPE("aggregateType"),
  AGGREGATE_ID("aggregateId"),
  REPLY_TO("replyTo"),
  SAGA_TYPE("sagaType"),
  SAGA_ID("sagaId"),
  IN_REPLY_TO("inReplyTo"),
  OUTCOME("outcome"),
  TRACE_PARENT("traceparent"),
  TRACE_STATE("tracestate");

  private final String value;
}
