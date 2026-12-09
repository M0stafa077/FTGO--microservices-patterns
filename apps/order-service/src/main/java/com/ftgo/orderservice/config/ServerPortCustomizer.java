package com.ftgo.orderservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ServerPortCustomizer implements WebServerFactoryCustomizer<ConfigurableWebServerFactory> {

  private final ServerSettings settings;

  @Override
  public void customize(ConfigurableWebServerFactory factory) {
    factory.setPort(settings.port());
  }
}
