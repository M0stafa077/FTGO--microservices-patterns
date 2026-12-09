package com.ftgo.orderservice.messaging;

import com.ftgo.orderservice.config.HandlerSettings;
import com.ftgo.orderservice.config.OutboxSettings;
import java.time.Clock;
import java.time.Instant;
import java.util.function.BiFunction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
class RetentionCleanup {

  private static final int BATCH_SIZE = 1_000;

  private final OutboxMessageRepository outboxMessageRepository;
  private final ProcessedMessageRepository processedMessageRepository;
  private final TransactionTemplate transactions;
  private final OutboxSettings outboxSettings;
  private final HandlerSettings handlerSettings;
  private final Clock clock;

  void run() {
    try {
      Instant now = clock.instant();
      int outboxMessages = deleteAll(
        outboxMessageRepository::deletePublishedBefore,
        now.minus(outboxSettings.retention())
      );
      int processedMessages = deleteAll(
        processedMessageRepository::deleteProcessedBefore,
        now.minus(handlerSettings.processedMessagesRetention())
      );
      if (outboxMessages + processedMessages > 0) {
        log
          .atInfo()
          .addKeyValue("outboxMessages", outboxMessages)
          .addKeyValue("processedMessages", processedMessages)
          .log("Old messaging rows deleted.");
      }
    } catch (RuntimeException exception) {
      log
        .atWarn()
        .setCause(exception)
        .log("The messaging retention cleanup failed. It tries again at the next run.");
    }
  }

  private int deleteAll(BiFunction<Instant, Integer, Integer> deleteBatch, Instant cutoff) {
    int total = 0;
    int deleted;
    do {
      deleted = transactions.execute(status -> deleteBatch.apply(cutoff, BATCH_SIZE));
      total += deleted;
    } while (deleted == BATCH_SIZE);
    return total;
  }
}
