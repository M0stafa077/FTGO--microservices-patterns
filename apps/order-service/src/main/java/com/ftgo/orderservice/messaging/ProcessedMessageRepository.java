package com.ftgo.orderservice.messaging;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ProcessedMessageRepository {

  private final JdbcClient jdbc;

  int markProcessed(String consumerGroup, UUID messageId, Instant processedAt) {
    return jdbc
      .sql(
        """
        insert into processed_messages (consumer_group, message_id, processed_at)
        values (:consumerGroup, :messageId, :processedAt)
        on conflict do nothing
        """
      )
      .param("consumerGroup", consumerGroup)
      .param("messageId", messageId)
      .param("processedAt", processedAt.atOffset(ZoneOffset.UTC))
      .update();
  }

  int deleteProcessedBefore(Instant cutoff, int limit) {
    return jdbc
      .sql(
        """
        delete from processed_messages where (consumer_group, message_id) in (
          select consumer_group, message_id from processed_messages
          where processed_at < :cutoff limit :limit
        )
        """
      )
      .param("cutoff", cutoff.atOffset(ZoneOffset.UTC))
      .param("limit", limit)
      .update();
  }
}
