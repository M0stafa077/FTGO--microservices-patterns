package com.ftgo.orderservice.order;

import com.ftgo.orderservice.exception.ResourceNotFoundException;
import java.util.UUID;

public class OrderNotFoundException extends ResourceNotFoundException {

  public OrderNotFoundException(UUID id) {
    super("order.not_found", "Order " + id + " does not exist.");
  }
}
