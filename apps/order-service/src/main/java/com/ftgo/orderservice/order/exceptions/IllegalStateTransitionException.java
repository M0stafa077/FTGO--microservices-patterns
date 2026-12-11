package com.ftgo.orderservice.order.exceptions;

import com.ftgo.orderservice.exception.RuleViolationException;
import com.ftgo.orderservice.order.OrderState;
import java.util.UUID;

public class IllegalStateTransitionException extends RuleViolationException {

  public IllegalStateTransitionException(UUID id, OrderState from, OrderState to) {
    super(
      "order.illegal_state_transition",
      "Order " + id + " cannot move from " + from + " to " + to + "."
    );
  }
}
