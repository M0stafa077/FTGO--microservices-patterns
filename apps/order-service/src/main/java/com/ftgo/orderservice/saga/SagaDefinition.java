package com.ftgo.orderservice.saga;

import java.util.List;

public interface SagaDefinition<D> {
  String sagaType();

  Class<D> dataType();

  List<SagaStep<D>> steps();
}
