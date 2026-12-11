package com.ftgo.orderservice.order.exceptions;

import com.ftgo.orderservice.exception.RuleViolationException;

public class UnknownMenuItemException extends RuleViolationException {

  public UnknownMenuItemException(String menuItemId) {
    super("order.unknown_menu_item", "The restaurant menu has no item \"" + menuItemId + "\".");
  }
}
