package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.config.HandlerSettings;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerPausingBackOffHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer.HeaderNames.HeadersToAdd;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.ListenerContainerPauseService;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods = false)
class KafkaErrorHandling {

  private static final String DEAD_LETTER_SUFFIX = ".dlq";
  private static final int ANY_PARTITION = -1;
  private static final long INITIAL_BACKOFF_MS = 200;
  private static final long BACKOFF_JITTER_MS = 100;
  private static final double BACKOFF_MULTIPLIER = 2;

  @Bean
  DefaultErrorHandler kafkaErrorHandler(
    HandlerSettings settings,
    KafkaTemplate<String, String> kafka,
    DeadLetterHeaders deadLetterHeaders,
    MessageFailureLog failureLog,
    KafkaListenerEndpointRegistry registry,
    TaskScheduler scheduler
  ) {
    BackOff limitedRetry = backOff(settings, settings.maxAttempts() - 1L);
    BackOff retryForever = backOff(settings, Long.MAX_VALUE);
    BackOff noRetry = new FixedBackOff(0, 0);

    DefaultErrorHandler handler = new DefaultErrorHandler(
      deadLetterRecoverer(kafka, deadLetterHeaders),
      limitedRetry,
      new ContainerPausingBackOffHandler(new ListenerContainerPauseService(registry, scheduler))
    );
    handler.setClassifications(Map.of(), true);
    handler.setBackOffFunction(
      (record, exception) ->
        switch (Failure.of(exception).failureClass()) {
          case DEAD_LETTER -> noRetry;
          case RETRY_FOREVER -> retryForever;
          case LIMITED_RETRY -> limitedRetry;
        }
    );
    handler.setRetryListeners(failureLog);
    return handler;
  }

  private static DeadLetterPublishingRecoverer deadLetterRecoverer(
    KafkaTemplate<String, String> kafka,
    DeadLetterHeaders deadLetterHeaders
  ) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
      kafka,
      KafkaErrorHandling::deadLetterTopicOf
    );
    recoverer.excludeHeader(HeadersToAdd.values());
    recoverer.setHeadersFunction(deadLetterHeaders::of);
    return recoverer;
  }

  private static TopicPartition deadLetterTopicOf(ConsumerRecord<?, ?> record, Exception ignored) {
    return new TopicPartition(record.topic() + DEAD_LETTER_SUFFIX, ANY_PARTITION);
  }

  private static BackOff backOff(HandlerSettings settings, long maxRetries) {
    ExponentialBackOff backOff = new ExponentialBackOff(INITIAL_BACKOFF_MS, BACKOFF_MULTIPLIER);
    backOff.setMaxInterval(settings.maxBackoff().toMillis());
    backOff.setJitter(BACKOFF_JITTER_MS);
    backOff.setMaxAttempts(maxRetries);
    return backOff;
  }
}
