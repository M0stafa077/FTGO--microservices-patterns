package com.ftgo.orderservice.observability;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.stereotype.Component;

@Component
class HealthObservationPredicate implements ObservationPredicate {

  private static final String HEALTH_PATH = "/health";

  @Override
  public boolean test(String name, Observation.Context context) {
    if (!(context instanceof ServerRequestObservationContext observed)) {
      return true;
    }
    HttpServletRequest request = observed.getCarrier();
    return request == null || !request.getRequestURI().startsWith(HEALTH_PATH);
  }
}
