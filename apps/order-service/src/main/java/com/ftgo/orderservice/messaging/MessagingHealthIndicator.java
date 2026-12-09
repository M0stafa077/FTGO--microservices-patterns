package com.ftgo.orderservice.messaging;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.DescribeClusterOptions;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class MessagingHealthIndicator implements HealthIndicator {

  private static final Duration KAFKA_TIMEOUT = Duration.ofSeconds(2);

  private final Admin kafkaAdmin;
  private final OutboxRelay relay;
  private final KafkaListenerEndpointRegistry listeners;

  @Override
  public Health health() {
    if (!isKafkaReachable()) {
      return Health.down().withDetail("reason", "Kafka is not reachable.").build();
    }
    if (!relay.isHealthy()) {
      return Health.down().withDetail("reason", "The outbox relay cannot publish.").build();
    }
    if (!listeners.getListenerContainers().stream().allMatch(MessageListenerContainer::isRunning)) {
      return Health.down().withDetail("reason", "A Kafka listener is not running.").build();
    }
    return Health.up().build();
  }

  private boolean isKafkaReachable() {
    try {
      kafkaAdmin
        .describeCluster(new DescribeClusterOptions().timeoutMs((int) KAFKA_TIMEOUT.toMillis()))
        .clusterId()
        .get(KAFKA_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
      return true;
    } catch (ExecutionException | TimeoutException exception) {
      return false;
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return false;
    }
  }
}
