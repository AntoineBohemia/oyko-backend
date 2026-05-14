package com.oyko.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;

@ConfigurationProperties(prefix = "oyko.bridge")
@Validated
public record BridgeProperties(
    @NotBlank String baseUrl,
    String clientId,
    String clientSecret
) {}
