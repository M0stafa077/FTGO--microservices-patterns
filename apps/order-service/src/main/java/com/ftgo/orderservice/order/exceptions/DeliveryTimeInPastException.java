package com.ftgo.orderservice.order.exceptions;

import com.ftgo.orderservice.exception.RuleViolationException;

public class DeliveryTimeInPastException extends RuleViolationException {

  public DeliveryTimeInPastException() {
    super("order.delivery_time_in_past", "The delivery time must be in the future.");
  }
}
