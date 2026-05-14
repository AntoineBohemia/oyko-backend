package com.oyko.recurring.domain.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringCharge(
    UUID id,
    UUID userId,
    String name,
    String description,
    long amountCents,
    Frequency frequency,
    Integer dayOfMonth,
    Integer monthOfYear,
    UUID categoryId,
    UUID accountId,
    boolean active,
    LocalDate startDate,
    LocalDate endDate,
    LocalDate nextOccurrenceDate,
    String notes,
    Instant createdAt
) {
}
