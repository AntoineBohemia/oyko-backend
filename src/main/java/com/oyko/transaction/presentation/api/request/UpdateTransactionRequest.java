package com.oyko.transaction.presentation.api.request;

import java.util.UUID;

public record UpdateTransactionRequest(
    UUID categorieId
) {
}
