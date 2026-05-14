package com.oyko.account.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateAccountRequest(
    String nom,
    String banque,
    String type,
    @DecimalMin("0") BigDecimal solde
) {
}
