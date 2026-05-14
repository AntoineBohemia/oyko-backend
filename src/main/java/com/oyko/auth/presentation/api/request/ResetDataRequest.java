package com.oyko.auth.presentation.api.request;

import jakarta.validation.constraints.NotBlank;

public record ResetDataRequest(
    @NotBlank String password
) {
}
