package com.ftgo.orderservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.database")
public record DatabaseSettings(
    @NotBlank @Size(max = 2048) @Pattern(regexp = "postgres(ql)?://.+") String url,
    @Min(1) @Max(100) int poolSize) {}
