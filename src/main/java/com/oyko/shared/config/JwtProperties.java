package com.oyko.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@ConfigurationProperties(prefix = "oyko.jwt")
@Validated
public record JwtProperties(
    @NotBlank @Size(min = 64) String secret,
    @Positive long accessTokenValidityMinutes,
    @Positive long refreshTokenValidityDays
) {}
