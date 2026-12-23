package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.observability.CorrelationIdFilter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class Outbox {

  private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern(
    "uuuu-MM-dd'T'HH:mm:ss.SSS'Z'"
  ).withZone(ZoneOffset.UTC);

  private final OutboxMessageRepository outboxMessageRepository;
  private final ContractSchemas schemas;
  private final MessageTracing tracing;
  private final JsonMapper jsonMapper;
  private final Clock clock;

  @Transactional(propagation = Propagation.MANDATORY)
  public UUID append(OutgoingMessage message) {
    JsonNode payload = jsonMapper.valueToTree(message.payload());
    schemas.validate(message.type(), payload);

    UUID messageId = UUID.randomUUID();
    Instant createdAt = clock.instant().truncatedTo(ChronoUnit.MILLIS);
    String correlationId = correlationIdOr(messageId);

    Map<String, String> headers = new LinkedHashMap<>();
    headers.put(HeaderName.TYPE.getValue(), message.type());
    headers.putAll(message.headers());
    headers.put(HeaderName.MESSAGE_ID.getValue(), messageId.toString());
    headers.put(HeaderName.TIMESTAMP.getValue(), TIMESTAMP_FORMAT.format(createdAt));
    headers.put(HeaderName.CORRELATION_ID.getValue(), correlationId);
    headers.putAll(tracing.created(message.topic(), message.type(), messageId, correlationId));

    outboxMessageRepository.insert(
      new OutboxMessage(
        messageId,
        message.topic(),
        message.key(),
        message.type(),
        jsonMapper.writeValueAsString(headers),
        jsonMapper.writeValueAsString(payload),
        createdAt
      )
    );
    return messageId;
  }

  private static String correlationIdOr(UUID messageId) {
    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
    return correlationId == null ? messageId.toString() : correlationId;
  }
}
