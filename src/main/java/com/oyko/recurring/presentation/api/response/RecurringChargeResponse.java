package com.oyko.recurring.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringChargeResponse(
    UUID id,
    String nom,
    String description,
    BigDecimal montant,
    String frequence,
    Integer jourDuMois,
    Integer moisDeLAnnee,
    UUID categorieId,
    UUID compteId,
    boolean actif,
    LocalDate prochainPrelevement,
    BigDecimal coutMensuel,
    BigDecimal coutAnnuel,
    String notes
) {
}
