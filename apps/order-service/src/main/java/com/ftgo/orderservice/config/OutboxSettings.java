package com.ftgo.orderservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.outbox")
public record OutboxSettings(
  @Min(50) @Max(60_000) int pollIntervalMs,
  @Min(1) @Max(1_000) int batchSize,
  @Min(1) @Max(365) int retentionDays
) {
  public Duration pollInterval() {
    return Duration.ofMillis(pollIntervalMs);
  }

  public Duration retention() {
    return Duration.ofDays(retentionDays);
  }
}
