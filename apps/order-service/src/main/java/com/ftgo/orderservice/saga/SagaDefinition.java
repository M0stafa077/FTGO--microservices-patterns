package com.ftgo.orderservice.saga;

import java.util.List;

interface SagaDefinition<D> {
  String sagaType();

  Class<D> dataType();

  List<SagaStep<D>> steps();
}
