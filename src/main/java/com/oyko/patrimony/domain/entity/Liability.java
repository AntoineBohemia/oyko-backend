package com.oyko.patrimony.domain.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Liability(
    UUID id,
    UUID userId,
    String name,
    LiabilityType liabilityType,
    String lender,
    long initialAmountCents,
    long currentAmountCents,
    Integer interestRateBasisPoints,
    Long monthlyPaymentCents,
    LocalDate startDate,
    LocalDate endDate,
    Integer dayOfMonth,
    boolean active,
    String notes,
    Instant createdAt
) {
}
