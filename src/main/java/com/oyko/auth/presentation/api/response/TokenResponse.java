package com.oyko.auth.presentation.api.response;

public record TokenResponse(
    MeResponse user,
    String accessToken,
    String refreshToken
) {
}
