package com.oyko.patrimony.presentation.rest;

import com.oyko.patrimony.domain.entity.Liability;
import com.oyko.patrimony.domain.entity.LiabilityType;
import com.oyko.patrimony.domain.service.LiabilityService;
import com.oyko.patrimony.presentation.api.request.CreateLiabilityRequest;
import com.oyko.patrimony.presentation.api.request.UpdateLiabilityRequest;
import com.oyko.patrimony.presentation.api.response.LiabilityListResponse;
import com.oyko.patrimony.presentation.api.response.LiabilityResponse;
import com.oyko.shared.exception.ValidationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/liabilities", produces = MediaType.APPLICATION_JSON_VALUE)
public class LiabilityResource {

    private final LiabilityService liabilityService;

    public LiabilityResource(LiabilityService liabilityService) {
        this.liabilityService = liabilityService;
    }

    @GetMapping
    @Operation(summary = "List liabilities with totals")
    public LiabilityListResponse listLiabilities(@AuthenticationPrincipal UUID userId) {
        var liabilities = liabilityService.listLiabilities(userId);
        var responses = liabilities.stream().map(this::toResponse).toList();

        long totalCurrentCents = liabilities.stream().mapToLong(Liability::currentAmountCents).sum();
        long totalMonthlyCents = liabilities.stream()
            .filter(l -> l.monthlyPaymentCents() != null)
            .mapToLong(Liability::monthlyPaymentCents)
            .sum();

        return new LiabilityListResponse(
            responses,
            new LiabilityListResponse.Totals(
                BigDecimal.valueOf(totalCurrentCents).movePointLeft(2),
                BigDecimal.valueOf(totalMonthlyCents).movePointLeft(2)
            )
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a liability")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Liability created"),
        @ApiResponse(responseCode = "400", description = "Validation error or inconsistent amounts")
    })
    public LiabilityResponse createLiability(@AuthenticationPrincipal UUID userId,
                                    @Valid @RequestBody CreateLiabilityRequest request) {
        LiabilityType type = parseLiabilityType(request.type());
        long initialCents = request.capitalInitial().movePointRight(2).longValueExact();
        long currentCents = request.capitalRestant().movePointRight(2).longValueExact();
        Integer rateBasisPoints = request.tauxInteret() != null
            ? request.tauxInteret().movePointRight(2).intValueExact() : null;
        Long monthlyCents = request.mensualite() != null
            ? request.mensualite().movePointRight(2).longValueExact() : null;

        var liability = liabilityService.createLiability(
            userId, request.nom(), type, request.preteur(), initialCents, currentCents,
            rateBasisPoints, monthlyCents, request.dateDebut(), request.dateFin(),
            request.jourPrelevement(), request.notes());
        return toResponse(liability);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a liability")
    public LiabilityResponse updateLiability(@AuthenticationPrincipal UUID userId,
                                    @PathVariable UUID id,
                                    @Valid @RequestBody UpdateLiabilityRequest request) {
        LiabilityType type = request.type() != null ? parseLiabilityType(request.type()) : null;
        Long initialCents = request.capitalInitial() != null
            ? request.capitalInitial().movePointRight(2).longValueExact() : null;
        Long currentCents = request.capitalRestant() != null
            ? request.capitalRestant().movePointRight(2).longValueExact() : null;
        Integer rateBasisPoints = request.tauxInteret() != null
            ? request.tauxInteret().movePointRight(2).intValueExact() : null;
        Long monthlyCents = request.mensualite() != null
            ? request.mensualite().movePointRight(2).longValueExact() : null;

        var liability = liabilityService.updateLiability(
            userId, id, request.nom(), type, request.preteur(), initialCents, currentCents,
            rateBasisPoints, monthlyCents, request.jourPrelevement(), request.notes());
        return toResponse(liability);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a liability")
    public void deleteLiability(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        liabilityService.deleteLiability(userId, id);
    }

    private LiabilityResponse toResponse(Liability l) {
        LocalDate nextPayment = l.dayOfMonth() != null
            ? LiabilityService.calculateNextPayment(l.dayOfMonth(), LocalDate.now()) : null;

        BigDecimal rate = l.interestRateBasisPoints() != null
            ? BigDecimal.valueOf(l.interestRateBasisPoints()).movePointLeft(2) : null;
        BigDecimal monthly = l.monthlyPaymentCents() != null
            ? BigDecimal.valueOf(l.monthlyPaymentCents()).movePointLeft(2) : null;

        return new LiabilityResponse(
            l.id(),
            l.name(),
            mapLiabilityTypeToFrench(l.liabilityType()),
            l.lender(),
            BigDecimal.valueOf(l.initialAmountCents()).movePointLeft(2),
            BigDecimal.valueOf(l.currentAmountCents()).movePointLeft(2),
            rate,
            monthly,
            l.startDate(),
            l.endDate(),
            l.dayOfMonth(),
            nextPayment,
            l.notes()
        );
    }

    private String mapLiabilityTypeToFrench(LiabilityType type) {
        return switch (type) {
            case MORTGAGE -> "immobilier";
            case CONSUMER_LOAN -> "consommation";
            case STUDENT_LOAN -> "etudiant";
            case AUTO_LOAN -> "auto";
            case CREDIT_CARD_DEBT -> "decouvert";
            case OTHER -> "autre";
        };
    }

    private LiabilityType parseLiabilityType(String frenchType) {
        return switch (frenchType) {
            case "immobilier" -> LiabilityType.MORTGAGE;
            case "consommation" -> LiabilityType.CONSUMER_LOAN;
            case "etudiant" -> LiabilityType.STUDENT_LOAN;
            case "auto" -> LiabilityType.AUTO_LOAN;
            case "decouvert" -> LiabilityType.CREDIT_CARD_DEBT;
            case "autre" -> LiabilityType.OTHER;
            default -> throw new ValidationException("INVALID_LIABILITY_TYPE",
                "Type must be: immobilier, consommation, etudiant, auto, decouvert, or autre");
        };
    }
}
