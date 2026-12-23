package com.ftgo.orderservice.order.exceptions;

import com.ftgo.platform.exception.RuleViolationException;
import java.util.UUID;

public class UnknownRestaurantException extends RuleViolationException {

  public UnknownRestaurantException(UUID id) {
    super("order.unknown_restaurant", "Restaurant " + id + " is not known.");
  }
}
