package com.oyko.transaction.presentation.api.response;

public record ImportResponse(
    int imported,
    int skipped
) {
}
