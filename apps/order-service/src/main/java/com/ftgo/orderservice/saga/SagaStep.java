package com.ftgo.orderservice.saga;

import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

public record SagaStep<D>(
  @Nullable SagaAction<D> action,
  @Nullable SagaAction<D> compensation,
  boolean isRetriable,
  @Nullable UnaryOperator<D> failureUpdate
) {
  public static <D> SagaStep<D> invoke(SagaAction<D> action) {
    return new SagaStep<>(action, null, false, null);
  }

  public static <D> SagaStep<D> compensateWith(SagaAction<D> compensation) {
    return new SagaStep<>(null, compensation, false, null);
  }

  public SagaStep<D> withCompensation(SagaAction<D> newCompensation) {
    return new SagaStep<>(action, newCompensation, isRetriable, failureUpdate);
  }

  public SagaStep<D> retriable() {
    return new SagaStep<>(action, compensation, true, failureUpdate);
  }

  public SagaStep<D> onFailure(UnaryOperator<D> newFailureUpdate) {
    return new SagaStep<>(action, compensation, isRetriable, newFailureUpdate);
  }

  @Nullable
  SagaAction<D> actionFor(boolean compensating) {
    return compensating ? compensation : action;
  }
}
