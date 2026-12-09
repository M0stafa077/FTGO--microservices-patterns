package com.ftgo.orderservice.messaging;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@RequiredArgsConstructor
class MessagingScheduling implements SchedulingConfigurer {

  private static final Duration RETENTION_CLEANUP_INTERVAL = Duration.ofHours(1);

  private final OutboxRelay relay;
  private final RetentionCleanup retentionCleanup;

  @Override
  public void configureTasks(ScheduledTaskRegistrar registrar) {
    registrar.addTriggerTask(relay::poll, context -> {
      Instant lastCompletion = context.lastCompletion();
      return lastCompletion == null
        ? context.getClock().instant()
        : lastCompletion.plus(relay.nextDelay());
    });

    registrar.addFixedDelayTask(retentionCleanup::run, RETENTION_CLEANUP_INTERVAL);
  }
}
