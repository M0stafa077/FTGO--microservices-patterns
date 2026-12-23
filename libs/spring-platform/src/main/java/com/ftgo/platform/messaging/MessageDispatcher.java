package com.ftgo.platform.messaging;

import com.ftgo.platform.exception.ApplicationException;
import com.ftgo.platform.exception.ResourceNotFoundException;
import com.ftgo.platform.exception.RuleViolationException;
import com.ftgo.platform.observability.CorrelationIdFilter;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.List;
import java.util.Set;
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
  private final Outbox outbox;
  private final Tracer tracer;
  private final Set<String> skippedTypes = ConcurrentHashMap.newKeySet();

  public void dispatch(ConsumerRecord<String, String> record, List<MessageHandler<?>> handlers) {
    String type = typeOf(record);
    handlers
      .stream()
      .filter(handler -> handler.type().equals(type))
      .findFirst()
      .ifPresentOrElse(handler -> handle(record, handler), () -> skip(record.topic(), type));
  }

  public void dispatchCommand(
    ConsumerRecord<String, String> record,
    List<CommandHandler<?>> handlers
  ) {
    String type = typeOf(record);
    handlers
      .stream()
      .filter(handler -> handler.type().equals(type))
      .findFirst()
      .ifPresentOrElse(handler -> handleCommand(record, handler), () -> skip(record.topic(), type));
  }

  public void dispatchReply(
    ConsumerRecord<String, String> record,
    Consumer<IncomingReply> receiver
  ) {
    IncomingReply reply = decoder.decodeReply(record);
    correlated(reply.correlationId(), () ->
      effectivelyOnce.process(reply.messageId(), () -> receiver.accept(reply))
    );
  }

  private String typeOf(ConsumerRecord<String, String> record) {
    return decoder
      .typeOf(record)
      .orElseThrow(() -> new InvalidMessageException("The message has no \"type\" header."));
  }

  private <T> void handle(ConsumerRecord<String, String> record, MessageHandler<T> handler) {
    IncomingMessage<T> message = decoder.decode(record, handler.payloadType());
    correlated(message.correlationId(), () ->
      effectivelyOnce.process(message.messageId(), () -> handler.work().accept(message.payload()))
    );
  }

  private <T> void handleCommand(ConsumerRecord<String, String> record, CommandHandler<T> handler) {
    IncomingCommand<T> command = decoder.decodeCommand(record, handler.payloadType());
    correlated(command.correlationId(), () -> {
      try {
        effectivelyOnce.process(command.messageId(), () -> {
          handler.work().accept(command.payload());
          outbox.append(OutgoingMessage.successReply(command, handler.replyType()));
        });
      } catch (ResourceNotFoundException | RuleViolationException exception) {
        // The failed transaction is rolled back, so the failure reply needs a transaction of its own.
        reject(command, handler.replyType(), exception);
      }
    });
  }

  private void reject(
    IncomingCommand<?> command,
    String replyType,
    ApplicationException exception
  ) {
    effectivelyOnce.process(command.messageId(), () ->
      outbox.append(OutgoingMessage.failureReply(command, replyType, exception.getCode()))
    );
    log
      .atInfo()
      .addKeyValue("messageId", command.messageId())
      .addKeyValue("type", command.type())
      .addKeyValue("sagaId", command.sagaId())
      .addKeyValue("code", exception.getCode())
      .log("Command rejected with a failure reply");
  }

  private void correlated(String correlationId, Runnable work) {
    Span span = tracer.currentSpan();
    if (span != null) {
      span.tag(CorrelationIdFilter.SPAN_TAG, correlationId);
    }

    MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
    try {
      work.run();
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
