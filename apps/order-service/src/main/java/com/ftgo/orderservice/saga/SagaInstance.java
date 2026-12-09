package com.ftgo.orderservice.saga;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "saga_instances")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class SagaInstance {

  @Id
  private UUID id;

  private String sagaType;

  @Enumerated(EnumType.STRING)
  private SagaStatus status;

  private int currentStep;

  @Column(name = "is_compensating")
  private boolean compensating;

  @JdbcTypeCode(SqlTypes.JSON)
  private String data;

  private @Nullable UUID awaitedMessageId;

  private @Nullable String failureReason;

  private Instant createdAt;

  private Instant updatedAt;

  @Version
  @Getter(AccessLevel.NONE)
  private @Nullable Integer version;

  private SagaInstance(String sagaType, String data, Instant now) {
    this.id = UUID.randomUUID();
    this.sagaType = sagaType;
    this.status = SagaStatus.RUNNING;
    this.currentStep = 0;
    this.compensating = false;
    this.data = data;
    this.createdAt = now;
    this.updatedAt = now;
  }

  static SagaInstance begin(String sagaType, String data, Instant now) {
    return new SagaInstance(sagaType, data, now);
  }

  boolean isRunning() {
    return status == SagaStatus.RUNNING;
  }

  boolean isWaitingFor(UUID messageId) {
    return isRunning() && messageId.equals(awaitedMessageId);
  }

  void waitFor(UUID messageId, Instant now) {
    verifyRunning();
    awaitedMessageId = messageId;
    updatedAt = now;
  }

  void replaceData(String newData, Instant now) {
    verifyRunning();
    data = newData;
    updatedAt = now;
  }

  void moveOn(Instant now) {
    verifyRunning();
    currentStep += compensating ? -1 : 1;
    awaitedMessageId = null;
    updatedAt = now;
  }

  void startCompensating(Instant now) {
    verifyRunning();
    compensating = true;
    currentStep -= 1;
    awaitedMessageId = null;
    updatedAt = now;
  }

  void complete(Instant now) {
    end(SagaStatus.COMPLETED, null, now);
  }

  void finishCompensation(Instant now) {
    end(SagaStatus.COMPENSATED, null, now);
  }

  void fail(String reason, Instant now) {
    end(SagaStatus.FAILED, reason, now);
  }

  private void end(SagaStatus endStatus, @Nullable String reason, Instant now) {
    verifyRunning();
    status = endStatus;
    failureReason = reason;
    awaitedMessageId = null;
    updatedAt = now;
  }

  private void verifyRunning() {
    if (!isRunning()) {
      throw new SagaAlreadyEndedException(id, status);
    }
  }
}
