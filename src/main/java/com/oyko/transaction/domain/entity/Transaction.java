package com.oyko.transaction.domain.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Transaction(
    UUID id,
    UUID accountId,
    String externalId,
    long amountCents,
    LocalDate transactionDate,
    LocalDate valueDate,
    String label,
    String counterpartyName,
    UUID categoryId,
    TransactionType transactionType,
    boolean pending,
    boolean recurring,
    String notes,
    Instant createdAt
) {
}
