package com.ftgo.orderservice.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.tracing")
public record TracingSettings(
    @NotBlank @Size(max = 2048) @Pattern(regexp = "https?://.+") String endpoint,
    @DecimalMin("0") @DecimalMax("1") double sampleRatio) {}
