package com.ftgo.orderservice.messaging;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ProcessedMessageRepository extends JpaRepository<ProcessedMessage, ProcessedMessageId> {
  @Modifying
  @Query(
    value = """
    insert into processed_messages (consumer_group, message_id, processed_at)
    values (:consumerGroup, :messageId, :processedAt)
    on conflict do nothing
    """,
    nativeQuery = true
  )
  int markProcessed(String consumerGroup, UUID messageId, Instant processedAt);

  @Modifying
  @Query(
    value = """
    delete from processed_messages where (consumer_group, message_id) in (
      select consumer_group, message_id from processed_messages
      where processed_at < :cutoff limit :limit
    )
    """,
    nativeQuery = true
  )
  int deleteProcessedBefore(Instant cutoff, int limit);
}
