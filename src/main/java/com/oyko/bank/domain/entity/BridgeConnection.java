package com.oyko.bank.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record BridgeConnection(
    UUID id,
    UUID userId,
    String bridgeItemId,
    String bankName,
    ConnectionStatus status,
    Instant lastSyncAt,
    Instant createdAt
) {
}
