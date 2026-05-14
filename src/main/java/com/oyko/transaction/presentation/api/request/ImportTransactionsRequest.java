package com.oyko.transaction.presentation.api.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ImportTransactionsRequest(
    @NotNull UUID compteId,
    @NotEmpty List<ImportTransaction> transactions
) {

    public record ImportTransaction(
        String externalId,
        @NotNull BigDecimal montant,
        @NotNull LocalDate dateTransaction,
        @NotNull String description,
        @NotNull String type,
        UUID categorieId,
        String contrepartie
    ) {
    }
}
