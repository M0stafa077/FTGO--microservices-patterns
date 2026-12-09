package com.ftgo.orderservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ftgo.access-token")
public record AccessTokenSettings(
    @NotBlank @Size(max = 256) String issuer,
    @NotBlank @Size(max = 256) String audience,
    @NotBlank @Size(max = 2048) @Pattern(regexp = "https?://.+") String jwksUrl) {}
