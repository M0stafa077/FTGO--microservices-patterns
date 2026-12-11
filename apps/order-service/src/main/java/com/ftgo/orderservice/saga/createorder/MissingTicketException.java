package com.ftgo.orderservice.saga.createorder;

import com.ftgo.orderservice.exception.RuleViolationException;
import java.util.UUID;

class MissingTicketException extends RuleViolationException {

  MissingTicketException(UUID orderId) {
    super(
      "order_creation.missing_ticket",
      "The Create Order saga of order " + orderId + " has no ticket id."
    );
  }
}
