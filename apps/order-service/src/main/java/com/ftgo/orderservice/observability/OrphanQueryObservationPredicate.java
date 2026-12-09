package com.ftgo.orderservice.observability;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
class OrphanQueryObservationPredicate implements ObservationPredicate {

  private static final String QUERY_PREFIX = "jdbc.";

  private final ObjectProvider<ObservationRegistry> registry;

  OrphanQueryObservationPredicate(ObjectProvider<ObservationRegistry> registry) {
    this.registry = registry;
  }

  @Override
  public boolean test(String name, Observation.Context context) {
    if (!name.startsWith(QUERY_PREFIX)) {
      return true;
    }
    return registry.getObject().getCurrentObservation() != null;
  }
}
