package com.oyko.category.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record Category(
    UUID id,
    UUID userId,
    String name,
    String icon,
    String color,
    boolean income,
    boolean system,
    Long monthlyBudgetCents,
    int sortOrder,
    Instant createdAt
) {
}
