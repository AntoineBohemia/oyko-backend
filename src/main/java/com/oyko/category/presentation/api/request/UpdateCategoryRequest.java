package com.oyko.category.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateCategoryRequest(
    String nom,
    String icone,
    String couleur,
    @DecimalMin("0") BigDecimal budgetMensuel
) {
}
