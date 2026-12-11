package com.ftgo.orderservice.order.exceptions;

import com.ftgo.orderservice.exception.RuleViolationException;

public class UnknownLineItemException extends RuleViolationException {

  public UnknownLineItemException(String menuItemId) {
    super(
      "order.unknown_line_item",
      "The order has no line item for menu item \"" + menuItemId + "\"."
    );
  }
}
