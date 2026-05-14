package com.oyko.category.presentation.api.response;

import java.math.BigDecimal;
import java.util.UUID;

public record CategoryResponse(
    UUID id,
    String nom,
    String icone,
    String couleur,
    String type,
    BigDecimal budgetMensuel
) {
}
