package com.ftgo.orderservice.messaging;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class OutboxMessageRepository {

  private final JdbcClient jdbc;

  void insert(OutboxMessage message) {
    jdbc
      .sql(
        """
        insert into outbox_messages
          (message_id, topic, partition_key, type, headers, payload, created_at)
        values
          (:messageId, :topic, :partitionKey, :type,
           cast(:headers as jsonb), cast(:payload as jsonb), :createdAt)
        """
      )
      .param("messageId", message.messageId())
      .param("topic", message.topic())
      .param("partitionKey", message.partitionKey())
      .param("type", message.type())
      .param("headers", message.headers())
      .param("payload", message.payload())
      .param("createdAt", message.createdAt().atOffset(ZoneOffset.UTC))
      .update();
  }

  boolean tryTransactionLock(long lockId) {
    return jdbc
      .sql("select pg_try_advisory_xact_lock(:lockId)")
      .param("lockId", lockId)
      .query(Boolean.class)
      .single();
  }

  List<OutboxMessage> lockUnpublished(int limit) {
    return jdbc
      .sql(
        """
        select message_id, topic, partition_key, type, headers, payload, created_at
        from outbox_messages
        where published_at is null
        order by id
        limit :limit
        for update
        """
      )
      .param("limit", limit)
      .query((row, rowNumber) -> messageOf(row))
      .list();
  }

  int markPublished(Collection<UUID> messageIds, Instant publishedAt) {
    return jdbc
      .sql(
        "update outbox_messages set published_at = :publishedAt where message_id in (:messageIds)"
      )
      .param("publishedAt", publishedAt.atOffset(ZoneOffset.UTC))
      .param("messageIds", messageIds)
      .update();
  }

  int deletePublishedBefore(Instant cutoff, int limit) {
    return jdbc
      .sql(
        """
        delete from outbox_messages where id in (
          select id from outbox_messages where published_at < :cutoff limit :limit
        )
        """
      )
      .param("cutoff", cutoff.atOffset(ZoneOffset.UTC))
      .param("limit", limit)
      .update();
  }

  private static OutboxMessage messageOf(ResultSet row) throws SQLException {
    return new OutboxMessage(
      row.getObject("message_id", UUID.class),
      row.getString("topic"),
      row.getString("partition_key"),
      row.getString("type"),
      row.getString("headers"),
      row.getString("payload"),
      row.getObject("created_at", OffsetDateTime.class).toInstant()
    );
  }
}
