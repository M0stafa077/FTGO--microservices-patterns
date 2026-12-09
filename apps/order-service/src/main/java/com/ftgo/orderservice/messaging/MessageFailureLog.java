package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.config.HandlerSettings;
import com.ftgo.orderservice.observability.CorrelationIdFilter;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.jspecify.annotations.Nullable;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class MessageFailureLog implements RetryListener {

  private final HandlerSettings settings;

  @Override
  public void failedDelivery(
    ConsumerRecord<?, ?> record,
    @Nullable Exception exception,
    int attempt
  ) {
    Failure failure = Failure.of(exception);
    if (!isRetried(failure.failureClass(), attempt)) {
      return;
    }

    String message =
      failure.failureClass() == FailureClass.RETRY_FOREVER
        ? "A dependency is unavailable. The listener pauses and retries the message."
        : "Message handling failed. The listener retries the message.";

    context(log.atWarn(), record, failure).addKeyValue("attempt", attempt).log(message);
  }

  private boolean isRetried(FailureClass failureClass, int attempt) {
    return switch (failureClass) {
      case DEAD_LETTER -> false;
      case RETRY_FOREVER -> true;
      case LIMITED_RETRY -> attempt < settings.maxAttempts();
    };
  }

  @Override
  public void recovered(ConsumerRecord<?, ?> record, @Nullable Exception exception) {
    context(log.atError(), record, Failure.of(exception)).log(
      "Message sent to the dead-letter topic."
    );
  }

  @Override
  public void recoveryFailed(
    ConsumerRecord<?, ?> record,
    @Nullable Exception original,
    Exception failure
  ) {
    context(log.atWarn(), record, Failure.of(original))
      .setCause(failure)
      .log("The dead-letter topic did not accept the message. The listener retries it.");
  }

  private static LoggingEventBuilder context(
    LoggingEventBuilder event,
    ConsumerRecord<?, ?> record,
    Failure failure
  ) {
    return event
      .setCause(failure.exception())
      .addKeyValue("code", failure.code())
      .addKeyValue("messageId", headerOf(record, HeaderName.MESSAGE_ID))
      .addKeyValue(CorrelationIdFilter.MDC_KEY, headerOf(record, HeaderName.CORRELATION_ID))
      .addKeyValue("type", headerOf(record, HeaderName.TYPE))
      .addKeyValue("topic", record.topic())
      .addKeyValue("partition", record.partition())
      .addKeyValue("offset", record.offset());
  }

  private static @Nullable String headerOf(ConsumerRecord<?, ?> record, HeaderName name) {
    Header header = record.headers().lastHeader(name.getValue());
    return header == null || header.value() == null
      ? null
      : new String(header.value(), StandardCharsets.UTF_8);
  }
}
