package com.ftgo.orderservice.saga;

import org.jspecify.annotations.Nullable;

record SagaStep<D>(
  @Nullable SagaAction<D> action,
  @Nullable SagaAction<D> compensation,
  boolean isRetriable
) {
  static <D> SagaStep<D> invoke(SagaAction<D> action) {
    return new SagaStep<>(action, null, false);
  }

  static <D> SagaStep<D> compensateWith(SagaAction<D> compensation) {
    return new SagaStep<>(null, compensation, false);
  }

  SagaStep<D> withCompensation(SagaAction<D> newCompensation) {
    return new SagaStep<>(action, newCompensation, isRetriable);
  }

  SagaStep<D> retriable() {
    return new SagaStep<>(action, compensation, true);
  }

  @Nullable
  SagaAction<D> actionFor(boolean compensating) {
    return compensating ? compensation : action;
  }
}
