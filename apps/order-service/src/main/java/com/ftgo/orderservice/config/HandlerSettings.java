package com.ftgo.orderservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.handlers")
public record HandlerSettings(
  @Min(1) @Max(100) int maxAttempts,
  @Min(100) @Max(600_000) int maxBackoffMs,
  @Min(1) @Max(365) int processedMessagesRetentionDays
) {
  public Duration maxBackoff() {
    return Duration.ofMillis(maxBackoffMs);
  }

  public Duration processedMessagesRetention() {
    return Duration.ofDays(processedMessagesRetentionDays);
  }
}
