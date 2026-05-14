package com.oyko.bank.presentation.api.response;

import java.util.UUID;

public record ConnectResponse(
    String connectUrl,
    UUID connectionId
) {
}
