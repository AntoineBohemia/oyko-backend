package com.oyko.patrimony.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Investment(
    UUID id,
    UUID userId,
    String name,
    AssetType assetType,
    String description,
    LocalDate purchaseDate,
    Long purchaseAmountCents,
    long currentValueCents,
    String ticker,
    String platform,
    BigDecimal quantity,
    Long purchasePricePerUnitCents,
    String notes,
    Instant createdAt
) {
}
