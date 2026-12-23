package com.ftgo.orderservice.saga;

import com.ftgo.platform.exception.ResourceNotFoundException;

class UnknownSagaTypeException extends ResourceNotFoundException {

  UnknownSagaTypeException(String sagaType) {
    super("saga.unknown_type", "No saga definition has the type \"" + sagaType + "\".");
  }
}
