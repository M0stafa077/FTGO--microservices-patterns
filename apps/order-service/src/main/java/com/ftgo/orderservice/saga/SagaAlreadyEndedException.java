package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.exception.RuleViolationException;
import java.util.UUID;

class SagaAlreadyEndedException extends RuleViolationException {

  SagaAlreadyEndedException(UUID id, SagaStatus status) {
    super("saga.already_ended", "Saga " + id + " has already ended as " + status + ".");
  }
}
