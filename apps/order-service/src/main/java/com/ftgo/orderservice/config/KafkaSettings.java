package com.ftgo.orderservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.kafka")
public record KafkaSettings(
  @NotNull
  @Size(max = 2048)
  @Pattern(regexp = "[A-Za-z0-9.-]+:[0-9]{1,5}(,[A-Za-z0-9.-]+:[0-9]{1,5})*")
  String brokers,
  @NotNull @Pattern(regexp = "[A-Za-z0-9._-]{1,100}") String clientId,
  @Min(1_000) @Max(60_000) int connectionTimeoutMs
) {
  public List<String> bootstrapServers() {
    return List.of(brokers.split(","));
  }

  public Duration connectionTimeout() {
    return Duration.ofMillis(connectionTimeoutMs);
  }
}
