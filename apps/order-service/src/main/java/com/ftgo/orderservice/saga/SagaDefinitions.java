package com.ftgo.orderservice.saga;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class SagaDefinitions {

  private final Map<String, SagaDefinition<?>> definitionsByType;

  SagaDefinitions(List<SagaDefinition<?>> definitions) {
    this.definitionsByType = definitions
      .stream()
      .collect(Collectors.toUnmodifiableMap(SagaDefinition::sagaType, Function.identity()));
  }

  SagaDefinition<?> get(String sagaType) {
    SagaDefinition<?> definition = definitionsByType.get(sagaType);
    if (definition == null) {
      throw new UnknownSagaTypeException(sagaType);
    }
    return definition;
  }
}
