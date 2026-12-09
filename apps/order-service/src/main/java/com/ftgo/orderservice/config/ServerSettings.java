package com.ftgo.orderservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.server")
public record ServerSettings(@Min(1) @Max(65_535) int port) {}
