package com.oyko.transaction.presentation.api.response;

import java.util.List;

public record TransactionListResponse(
    List<TransactionResponse> transactions,
    long total,
    int limit,
    int offset
) {
}
