package com.ftgo.orderservice.order.exceptions;

import com.ftgo.orderservice.exception.RuleViolationException;

public class DuplicateLineItemException extends RuleViolationException {

  public DuplicateLineItemException(String menuItemId) {
    super(
      "order.duplicate_line_item",
      "The order has more than one line item for menu item \"" + menuItemId + "\"."
    );
  }
}
