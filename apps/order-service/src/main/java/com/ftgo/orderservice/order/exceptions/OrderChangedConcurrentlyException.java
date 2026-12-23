package com.ftgo.orderservice.order.exceptions;

import com.ftgo.platform.exception.ConflictException;
import java.util.UUID;

public class OrderChangedConcurrentlyException extends ConflictException {

  public OrderChangedConcurrentlyException(UUID id, Throwable cause) {
    super(
      "aggregate.concurrent_modification",
      "Order " + id + " was changed by another request. Reload it and try again.",
      cause
    );
  }
}
