package com.oyko.transaction.presentation.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateTransactionRequest(
    @NotNull BigDecimal montant,
    @NotNull UUID compteId,
    @NotBlank String description,
    @NotBlank String type,
    @NotNull LocalDate dateTransaction,
    UUID categorieId,
    String contrepartie,
    String notes
) {
}
