package com.ftgo.orderservice.config;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.health.actuate.endpoint.StatusAggregator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

@Component
class LowercaseStatusAggregator implements StatusAggregator {

  private final StatusAggregator standardOrder = StatusAggregator.getDefault();

  @Override
  public Status getAggregateStatus(Set<Status> statuses) {
    Set<Status> uppercase =
        statuses.stream()
            .map(status -> new Status(status.getCode().toUpperCase(Locale.ROOT)))
            .collect(Collectors.toSet());
    Status aggregate = standardOrder.getAggregateStatus(uppercase);
    return new Status(aggregate.getCode().toLowerCase(Locale.ROOT));
  }
}
