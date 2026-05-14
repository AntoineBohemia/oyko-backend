package com.oyko.account.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateAccountRequest(
    @NotBlank String nom,
    String banque,
    @NotBlank String type,
    @NotNull @DecimalMin("0") BigDecimal solde
) {
}
