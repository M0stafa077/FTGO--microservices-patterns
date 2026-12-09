package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.observability.CorrelationIdFilter;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class MessageTracing {

  private static final String SYSTEM = "kafka";
  private static final String CREATE = "create";
  private static final String SEND = "send";
  private static final String SYSTEM_TAG = "messaging.system";
  private static final String OPERATION_TAG = "messaging.operation.type";
  private static final String DESTINATION_TAG = "messaging.destination.name";
  private static final String MESSAGE_ID_TAG = "messaging.message.id";
  private static final String MESSAGE_TYPE_TAG = "ftgo.message.type";

  private final Tracer tracer;
  private final Propagator propagator;

  Map<String, String> created(String topic, String type, UUID messageId, String correlationId) {
    Span span = tracer
      .spanBuilder()
      .name(CREATE + " " + topic)
      .kind(Span.Kind.PRODUCER)
      .tag(SYSTEM_TAG, SYSTEM)
      .tag(OPERATION_TAG, CREATE)
      .tag(DESTINATION_TAG, topic)
      .tag(MESSAGE_ID_TAG, messageId.toString())
      .tag(MESSAGE_TYPE_TAG, type)
      .tag(CorrelationIdFilter.SPAN_TAG, correlationId)
      .start();
    Map<String, String> carrier = new HashMap<>();
    propagator.inject(span.context(), carrier, (ignored, key, value) -> carrier.put(key, value));
    span.end();
    return traceHeadersOf(carrier);
  }

  Span sending(ProducerRecord<String, String> record) {
    Headers headers = record.headers();
    Span.Builder builder = propagator
      .extract(headers, (carrier, key) -> valueOf(headers, key))
      .name(SEND + " " + record.topic())
      .kind(Span.Kind.PRODUCER)
      .tag(SYSTEM_TAG, SYSTEM)
      .tag(OPERATION_TAG, SEND)
      .tag(DESTINATION_TAG, record.topic());
    builder = tagIfPresent(builder, MESSAGE_ID_TAG, valueOf(headers, HeaderName.MESSAGE_ID));
    builder = tagIfPresent(builder, MESSAGE_TYPE_TAG, valueOf(headers, HeaderName.TYPE));
    return builder.start();
  }

  void sent(Span span, @Nullable Throwable failure) {
    if (failure != null) {
      span.error(failure);
    }
    span.end();
  }

  private static Map<String, String> traceHeadersOf(Map<String, String> carrier) {
    Map<String, String> headers = new LinkedHashMap<>();
    for (HeaderName name : List.of(HeaderName.TRACE_PARENT, HeaderName.TRACE_STATE)) {
      String value = carrier.get(name.getValue());
      if (value != null) {
        headers.put(name.getValue(), value);
      }
    }
    return headers;
  }

  private static @Nullable String valueOf(Headers headers, HeaderName name) {
    return valueOf(headers, name.getValue());
  }

  private static @Nullable String valueOf(Headers headers, String name) {
    Header header = headers.lastHeader(name);
    return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
  }

  private static Span.Builder tagIfPresent(
    Span.Builder builder,
    String tag,
    @Nullable String value
  ) {
    return value == null ? builder : builder.tag(tag, value);
  }
}
