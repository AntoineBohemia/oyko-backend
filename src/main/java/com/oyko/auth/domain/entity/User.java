package com.oyko.auth.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record User(
    UUID id,
    String email,
    String firstName,
    String lastName,
    Long monthlyIncomeCents,
    Long savingsGoalCents,
    String managementMode,
    boolean onboardingCompleted,
    Instant createdAt
) {
}
