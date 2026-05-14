package com.oyko.bank.presentation.api.response;

public record SyncResponse(
    int accountsSynced,
    int transactionsImported,
    String provider
) {
}
