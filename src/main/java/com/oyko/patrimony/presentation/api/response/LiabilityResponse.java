package com.oyko.patrimony.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record LiabilityResponse(
    UUID id,
    String nom,
    String type,
    String preteur,
    BigDecimal capitalInitial,
    BigDecimal capitalRestant,
    BigDecimal tauxInteret,
    BigDecimal mensualite,
    LocalDate dateDebut,
    LocalDate dateFin,
    Integer jourPrelevement,
    LocalDate prochainPrelevement,
    String notes
) {
}
