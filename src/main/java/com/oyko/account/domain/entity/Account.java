package com.oyko.account.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record Account(
    UUID id,
    UUID userId,
    String name,
    String bankName,
    AccountType accountType,
    String iban,
    long balanceCents,
    boolean manual,
    boolean active,
    Instant createdAt
) {
}
