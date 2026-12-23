package com.ftgo.platform.messaging;

import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class EffectivelyOnce {

  private final ProcessedMessageRepository processedMessageRepository;
  private final Clock clock;
  private final String consumerGroup;

  EffectivelyOnce(
    ProcessedMessageRepository processedMessageRepository,
    Clock clock,
    @Value("${spring.kafka.consumer.group-id}") String consumerGroup
  ) {
    this.processedMessageRepository = processedMessageRepository;
    this.clock = clock;
    this.consumerGroup = consumerGroup;
  }

  @Transactional
  public void process(UUID messageId, Runnable work) {
    int inserted = processedMessageRepository.markProcessed(
      consumerGroup,
      messageId,
      clock.instant()
    );
    if (inserted == 0) {
      return;
    }

    work.run();
  }
}
