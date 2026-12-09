package com.ftgo.orderservice.messaging;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface OutboxMessageRepository extends JpaRepository<OutboxMessage, Long> {
  @Query(value = "select pg_try_advisory_xact_lock(:lockId)", nativeQuery = true)
  boolean tryTransactionLock(long lockId);

  @Query(
    value = "select * from outbox_messages where published_at is null" +
      " order by id limit :limit for update",
    nativeQuery = true
  )
  List<OutboxMessage> lockUnpublished(int limit);

  @Modifying
  @Query("update OutboxMessage m set m.publishedAt = :publishedAt where m.messageId in :messageIds")
  int markPublished(Collection<UUID> messageIds, Instant publishedAt);

  @Modifying
  @Query(
    value = """
    delete from outbox_messages where id in (
      select id from outbox_messages where published_at < :cutoff limit :limit
    )
    """,
    nativeQuery = true
  )
  int deletePublishedBefore(Instant cutoff, int limit);
}
