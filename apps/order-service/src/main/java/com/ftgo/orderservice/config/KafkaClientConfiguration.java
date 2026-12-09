package com.ftgo.orderservice.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.admin.Admin;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaConsumerFactoryCustomizer;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.support.ProducerListener;

@Configuration(proxyBeanMethods = false)
class KafkaClientConfiguration {

  private static final String ADMIN_CLIENT_SUFFIX = "-admin";

  @Bean
  KafkaConnectionDetails kafkaConnectionDetails(KafkaSettings settings) {
    List<String> bootstrapServers = settings.bootstrapServers();
    return () -> bootstrapServers;
  }

  @Bean
  DefaultKafkaConsumerFactoryCustomizer kafkaConsumerClientCustomizer(KafkaSettings settings) {
    return factory -> factory.updateConfigs(clientConfigs(settings));
  }

  @Bean
  DefaultKafkaProducerFactoryCustomizer kafkaProducerClientCustomizer(KafkaSettings settings) {
    return factory -> factory.updateConfigs(clientConfigs(settings));
  }

  @Bean(destroyMethod = "close")
  Admin kafkaAdminClient(KafkaAdmin kafkaAdmin, KafkaSettings settings) {
    Map<String, Object> configs = new HashMap<>(kafkaAdmin.getConfigurationProperties());
    configs.putAll(clientConfigs(settings));
    configs.put(CommonClientConfigs.CLIENT_ID_CONFIG, settings.clientId() + ADMIN_CLIENT_SUFFIX);
    return Admin.create(configs);
  }

  // Boot's default LoggingProducerListener logs every failed send at ERROR, with the payload.
  // The outbox relay logs its own failures once.
  @Bean
  ProducerListener<Object, Object> silentProducerListener() {
    return new ProducerListener<>() {};
  }

  private static Map<String, Object> clientConfigs(KafkaSettings settings) {
    long connectionTimeout = settings.connectionTimeout().toMillis();
    return Map.of(
      CommonClientConfigs.CLIENT_ID_CONFIG,
      settings.clientId(),
      CommonClientConfigs.SOCKET_CONNECTION_SETUP_TIMEOUT_MS_CONFIG,
      connectionTimeout,
      CommonClientConfigs.SOCKET_CONNECTION_SETUP_TIMEOUT_MAX_MS_CONFIG,
      connectionTimeout
    );
  }
}
