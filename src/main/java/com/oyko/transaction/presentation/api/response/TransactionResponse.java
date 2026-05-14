package com.oyko.transaction.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
    UUID id,
    String description,
    BigDecimal montant,
    LocalDate dateTransaction,
    UUID categorieId,
    String categorieNom,
    String categorieIcone,
    UUID compteId,
    String compteNom,
    String type,
    String contrepartie,
    boolean estPending,
    boolean estRecurrent,
    String notes
) {
}
