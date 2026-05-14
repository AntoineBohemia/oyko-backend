package com.oyko.category.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CreateCategoryRequest(
    @NotBlank String nom,
    String icone,
    String couleur,
    @NotBlank String type,
    @DecimalMin("0") BigDecimal budgetMensuel
) {
}
