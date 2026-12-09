package com.ftgo.orderservice.messaging;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "outbox_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private @Nullable Long id;

  private UUID messageId;

  private String topic;

  private String partitionKey;

  private String type;

  @JdbcTypeCode(SqlTypes.JSON)
  private String headers;

  @JdbcTypeCode(SqlTypes.JSON)
  private String payload;

  private Instant createdAt;

  private @Nullable Instant publishedAt;

  OutboxMessage(
    UUID messageId,
    String topic,
    String partitionKey,
    String type,
    String headers,
    String payload,
    Instant createdAt
  ) {
    this.messageId = messageId;
    this.topic = topic;
    this.partitionKey = partitionKey;
    this.type = type;
    this.headers = headers;
    this.payload = payload;
    this.createdAt = createdAt;
  }
}
