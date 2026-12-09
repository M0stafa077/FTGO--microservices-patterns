package com.ftgo.orderservice.saga;

import com.ftgo.orderservice.exception.ResourceNotFoundException;
import java.util.UUID;

class SagaNotFoundException extends ResourceNotFoundException {

  SagaNotFoundException(UUID id) {
    super("saga.not_found", "Saga " + id + " does not exist.");
  }
}
