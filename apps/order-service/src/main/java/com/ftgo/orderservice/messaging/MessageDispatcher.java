package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.observability.CorrelationIdFilter;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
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

  public void dispatchReply(
    ConsumerRecord<String, String> record,
    Consumer<IncomingReply> receiver
  ) {
    IncomingReply reply = decoder.decodeReply(record);
    process(reply.messageId(), reply.correlationId(), () -> receiver.accept(reply));
  }

  private <T> void handle(ConsumerRecord<String, String> record, MessageHandler<T> handler) {
    IncomingMessage<T> message = decoder.decode(record, handler.payloadType());
    process(message.messageId(), message.correlationId(), () ->
      handler.work().accept(message.payload())
    );
  }

  private void process(UUID messageId, String correlationId, Runnable work) {
    Span span = tracer.currentSpan();
    if (span != null) {
      span.tag(CorrelationIdFilter.SPAN_TAG, correlationId);
    }

    MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
    try {
      effectivelyOnce.process(messageId, work);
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
