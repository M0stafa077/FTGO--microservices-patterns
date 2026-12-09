package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.config.OutboxSettings;
import com.ftgo.orderservice.exception.ServiceUnavailableException;
import io.micrometer.tracing.Span;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

  private static final long LOCK_ID = 7_301_946_221L;
  private static final long INITIAL_BACKOFF_MS = 200;
  private static final long MAX_BACKOFF_MS = 30_000;
  private static final int MAX_BACKOFF_DOUBLINGS = 16;
  private static final int HEADER_NAME_MAX_LENGTH = 64;
  private static final int HEADER_VALUE_MAX_LENGTH = 2048;

  private final OutboxMessageRepository outboxMessageRepository;
  private final KafkaTemplate<String, String> kafka;
  private final TransactionTemplate transactions;
  private final MessageTracing tracing;
  private final JsonMapper jsonMapper;
  private final OutboxSettings settings;
  private final Clock clock;
  private final AtomicInteger consecutiveFailures = new AtomicInteger();
  private volatile Duration nextDelay = Duration.ZERO;

  public boolean isHealthy() {
    return consecutiveFailures.get() == 0;
  }

  Duration nextDelay() {
    return nextDelay;
  }

  void poll() {
    try {
      int published = transactions.execute(status -> publishBatch());
      consecutiveFailures.set(0);
      nextDelay = published < settings.batchSize() ? settings.pollInterval() : Duration.ZERO;
    } catch (RuntimeException exception) {
      int failures = consecutiveFailures.incrementAndGet();
      nextDelay = backoff(failures);
      log
        .atWarn()
        .addKeyValue("attempt", failures)
        .addKeyValue("retryInMs", nextDelay.toMillis())
        .setCause(exception)
        .log("The outbox relay could not publish. It tries again after a backoff.");
    }
  }

  private int publishBatch() {
    if (!outboxMessageRepository.tryTransactionLock(LOCK_ID)) {
      return 0;
    }

    List<OutboxMessage> batch = outboxMessageRepository.lockUnpublished(settings.batchSize());
    if (batch.isEmpty()) {
      return 0;
    }

    List<ProducerRecord<String, String>> records = batch.stream().map(this::recordOf).toList();
    awaitAcknowledgements(records.stream().map(this::send).toList());

    Instant publishedAt = clock.instant();
    outboxMessageRepository.markPublished(
      batch.stream().map(OutboxMessage::getMessageId).toList(),
      publishedAt
    );

    log
      .atInfo()
      .addKeyValue("published", batch.size())
      .addKeyValue(
        "lagMs",
        Duration.between(batch.getFirst().getCreatedAt(), publishedAt).toMillis()
      )
      .log("Outbox messages published.");
    return batch.size();
  }

  private ProducerRecord<String, String> recordOf(OutboxMessage message) {
    RecordHeaders headers = new RecordHeaders();
    headersOf(message).forEach((name, value) ->
      headers.add(name, value.getBytes(StandardCharsets.UTF_8))
    );
    return new ProducerRecord<>(
      message.getTopic(),
      null,
      message.getPartitionKey(),
      compact(message.getPayload()),
      headers
    );
  }

  private CompletableFuture<SendResult<String, String>> send(
    ProducerRecord<String, String> record
  ) {
    Span span = tracing.sending(record);
    try {
      return kafka.send(record).whenComplete((result, failure) -> tracing.sent(span, failure));
    } catch (RuntimeException exception) {
      tracing.sent(span, exception);
      throw exception;
    }
  }

  private Map<String, String> headersOf(OutboxMessage message) {
    JsonNode stored = jsonMapper.readTree(message.getHeaders());
    Map<String, String> headers = new LinkedHashMap<>();
    stored.properties().forEach(header -> {
      String name = header.getKey();
      JsonNode value = header.getValue();
      if (!isValidHeader(name, value)) {
        throw new IllegalStateException(
          "The outbox message " + message.getMessageId() + " has an invalid header."
        );
      }
      headers.put(name, value.stringValue());
    });
    return headers;
  }

  private static boolean isValidHeader(String name, JsonNode value) {
    return (
      !name.isEmpty() &&
      name.length() <= HEADER_NAME_MAX_LENGTH &&
      value.isString() &&
      value.stringValue().length() <= HEADER_VALUE_MAX_LENGTH
    );
  }

  private String compact(String payload) {
    return jsonMapper.writeValueAsString(jsonMapper.readTree(payload));
  }

  private static void awaitAcknowledgements(
    List<CompletableFuture<SendResult<String, String>>> sends
  ) {
    try {
      CompletableFuture.allOf(sends.toArray(new CompletableFuture<?>[0])).join();
    } catch (CompletionException exception) {
      throw new ServiceUnavailableException(
        "kafka.unavailable",
        "Kafka did not acknowledge the messages.",
        exception.getCause()
      );
    }
  }

  private static Duration backoff(int failures) {
    long exponential = INITIAL_BACKOFF_MS << Math.min(failures - 1, MAX_BACKOFF_DOUBLINGS);
    long ceiling = Math.min(MAX_BACKOFF_MS, exponential);
    return Duration.ofMillis(ThreadLocalRandom.current().nextLong(1, ceiling + 1));
  }
}
