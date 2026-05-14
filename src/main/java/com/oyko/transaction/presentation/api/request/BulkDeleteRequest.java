package com.oyko.transaction.presentation.api.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record BulkDeleteRequest(
    @NotEmpty List<UUID> ids
) {
}
