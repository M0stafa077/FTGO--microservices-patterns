package com.ftgo.platform.observability;

import com.ftgo.platform.config.TracingSettings;
import io.opentelemetry.sdk.trace.samplers.Sampler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SamplerConfiguration {

  @Bean
  Sampler sampler(TracingSettings settings) {
    return Sampler.parentBased(Sampler.traceIdRatioBased(settings.sampleRatio()));
  }
}
