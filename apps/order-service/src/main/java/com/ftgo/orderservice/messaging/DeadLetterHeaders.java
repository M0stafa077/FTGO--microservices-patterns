package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.config.HandlerSettings;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DeadLetterHeaders {

  private final HandlerSettings settings;

  Headers of(ConsumerRecord<?, ?> record, Exception exception) {
    Failure failure = Failure.of(exception);

    RecordHeaders headers = new RecordHeaders();
    add(headers, "errorCode", failure.code());
    add(headers, "errorMessage", failure.description());
    add(headers, "attempts", String.valueOf(failure.attempts(settings.maxAttempts())));
    add(headers, "sourceTopic", record.topic());
    add(headers, "sourcePartition", String.valueOf(record.partition()));
    add(headers, "sourceOffset", String.valueOf(record.offset()));

    return headers;
  }

  private static void add(Headers headers, String name, String value) {
    headers.add(name, value.getBytes(StandardCharsets.UTF_8));
  }
}
