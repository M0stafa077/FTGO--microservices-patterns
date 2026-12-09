package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.observability.CorrelationIdFilter;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageDispatcher {

  private final IncomingMessageDecoder decoder;
  private final EffectivelyOnce effectivelyOnce;
  private final Tracer tracer;
  private final Set<String> skippedTypes = ConcurrentHashMap.newKeySet();

  public void dispatch(ConsumerRecord<String, String> record, List<MessageHandler<?>> handlers) {
    String type = decoder
      .typeOf(record)
      .orElseThrow(() -> new InvalidMessageException("The message has no \"type\" header."));
    Optional<MessageHandler<?>> handler = handlers
      .stream()
      .filter(candidate -> candidate.type().equals(type))
      .findFirst();
    if (handler.isEmpty()) {
      skip(record.topic(), type);
      return;
    }

    handle(record, handler.get());
  }

  private <T> void handle(ConsumerRecord<String, String> record, MessageHandler<T> handler) {
    IncomingMessage<T> message = decoder.decode(record, handler.payloadType());

    Span span = tracer.currentSpan();
    if (span != null) {
      span.tag(CorrelationIdFilter.SPAN_TAG, message.correlationId());
    }

    MDC.put(CorrelationIdFilter.MDC_KEY, message.correlationId());
    try {
      effectivelyOnce.process(message, () -> handler.work().accept(message.payload()));
    } finally {
      MDC.remove(CorrelationIdFilter.MDC_KEY);
    }
  }

  private void skip(String topic, String type) {
    if (skippedTypes.add(type)) {
      log
        .atWarn()
        .addKeyValue("topic", topic)
        .addKeyValue("type", type)
        .log("No handler for this message type. The service skips it.");
    }
  }
}
