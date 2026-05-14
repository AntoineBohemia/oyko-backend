package com.oyko.account.presentation.api.response;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(
    UUID id,
    String nom,
    String banque,
    String type,
    BigDecimal solde,
    String iban
) {
}
