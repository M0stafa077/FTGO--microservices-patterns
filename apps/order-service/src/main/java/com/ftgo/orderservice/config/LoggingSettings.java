package com.ftgo.orderservice.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.logging")
public record LoggingSettings(
    @NotNull @Pattern(regexp = "fatal|error|warn|info|debug|trace") String level) {}
