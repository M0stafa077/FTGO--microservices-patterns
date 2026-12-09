package com.ftgo.orderservice.observability;

import com.ftgo.orderservice.config.TracingSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.otlp.OtlpTracingConnectionDetails;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.otlp.Transport;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class TracingConnectionDetails implements OtlpTracingConnectionDetails {

  private final TracingSettings settings;

  @Override
  public String getUrl(Transport transport) {
    return settings.endpoint();
  }
}
