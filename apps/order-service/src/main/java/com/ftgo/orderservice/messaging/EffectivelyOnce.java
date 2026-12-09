package com.ftgo.orderservice.messaging;

import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class EffectivelyOnce {

  private static final String CONSUMER_GROUP = "order-service";

  private final ProcessedMessageRepository processedMessageRepository;
  private final Clock clock;

  @Transactional
  public void process(UUID messageId, Runnable work) {
    int inserted = processedMessageRepository.markProcessed(
      CONSUMER_GROUP,
      messageId,
      clock.instant()
    );
    if (inserted == 0) {
      return;
    }

    work.run();
  }
}
