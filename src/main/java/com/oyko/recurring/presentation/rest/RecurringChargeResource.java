package com.oyko.recurring.presentation.rest;

import com.oyko.category.domain.service.CategoryService;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.entity.RecurringCharge;
import com.oyko.recurring.domain.service.NextOccurrenceCalculator;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.recurring.presentation.api.request.CreateRecurringChargeRequest;
import com.oyko.recurring.presentation.api.request.UpdateRecurringChargeRequest;
import com.oyko.recurring.presentation.api.response.RecurringChargeListResponse;
import com.oyko.recurring.presentation.api.response.RecurringChargeResponse;
import com.oyko.shared.exception.ValidationException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "/api/v1/recurring-charges", produces = MediaType.APPLICATION_JSON_VALUE)
public class RecurringChargeResource {

    private final RecurringChargeService recurringChargeService;
    private final CategoryService categoryService;

    public RecurringChargeResource(RecurringChargeService recurringChargeService,
                                    CategoryService categoryService) {
        this.recurringChargeService = recurringChargeService;
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List recurring charges with aggregations and timeline")
    public RecurringChargeListResponse listRecurringCharges(@AuthenticationPrincipal UUID userId) {
        var charges = recurringChargeService.listCharges(userId);
        var categories = categoryService.listCategories(userId).stream()
            .collect(Collectors.toMap(c -> c.id(), c -> c.name()));

        var responses = charges.stream().map(this::toResponse).toList();

        var activeCharges = charges.stream().filter(RecurringCharge::active).toList();

        // Totals
        long totalMonthlyCents = activeCharges.stream()
            .mapToLong(RecurringChargeService::monthlyCostCents).sum();
        long totalAnnualCents = totalMonthlyCents * 12;

        // Category breakdown
        var breakdown = activeCharges.stream()
            .collect(Collectors.groupingBy(
                c -> c.categoryId() != null ? c.categoryId() : UUID.fromString("00000000-0000-0000-0000-000000000000"),
                Collectors.summingLong(RecurringChargeService::monthlyCostCents)
            ))
            .entrySet().stream()
            .map(e -> new RecurringChargeListResponse.CategoryBreakdown(
                e.getKey(),
                categories.getOrDefault(e.getKey(), "Sans catégorie"),
                BigDecimal.valueOf(e.getValue()).movePointLeft(2)
            ))
            .toList();

        // Timeline: next 12 occurrences across all active charges
        List<RecurringChargeListResponse.TimelineEntry> timeline = new ArrayList<>();
        for (var charge : activeCharges) {
            LocalDate date = charge.nextOccurrenceDate();
            if (date == null) {
                date = NextOccurrenceCalculator.calculate(
                    charge.frequency(), charge.dayOfMonth(), charge.monthOfYear(), LocalDate.now());
            }
            for (int i = 0; i < 12 && date != null; i++) {
                timeline.add(new RecurringChargeListResponse.TimelineEntry(
                    date, charge.name(), BigDecimal.valueOf(charge.amountCents()).movePointLeft(2)));
                date = NextOccurrenceCalculator.calculate(
                    charge.frequency(), charge.dayOfMonth(), charge.monthOfYear(), date.plusDays(1));
            }
        }
        timeline.sort(Comparator.comparing(RecurringChargeListResponse.TimelineEntry::date));
        timeline = timeline.stream().limit(12).toList();

        return new RecurringChargeListResponse(
            responses,
            timeline,
            breakdown,
            new RecurringChargeListResponse.Totals(
                BigDecimal.valueOf(totalMonthlyCents).movePointLeft(2),
                BigDecimal.valueOf(totalAnnualCents).movePointLeft(2)
            )
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a recurring charge")
    public RecurringChargeResponse createRecurringCharge(@AuthenticationPrincipal UUID userId,
                                          @Valid @RequestBody CreateRecurringChargeRequest request) {
        Frequency frequency = parseFrequency(request.frequence());
        long amountCents = request.montant().movePointRight(2).longValueExact();

        var charge = recurringChargeService.createCharge(
            userId, request.nom(), request.description(), amountCents, frequency,
            request.jourDuMois(), request.moisDeLAnnee(), request.categorieId(),
            request.compteId(), request.dateDebut(), request.dateFin(), request.notes());
        return toResponse(charge);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a recurring charge")
    public RecurringChargeResponse updateRecurringCharge(@AuthenticationPrincipal UUID userId,
                                          @PathVariable UUID id,
                                          @Valid @RequestBody UpdateRecurringChargeRequest request) {
        Frequency frequency = request.frequence() != null ? parseFrequency(request.frequence()) : null;
        Long amountCents = request.montant() != null
            ? request.montant().movePointRight(2).longValueExact()
            : null;

        var charge = recurringChargeService.updateCharge(
            userId, id, request.nom(), request.description(), amountCents, frequency,
            request.jourDuMois(), request.moisDeLAnnee(), request.categorieId(),
            request.compteId(), request.notes());
        return toResponse(charge);
    }

    @PatchMapping("/{id}/toggle")
    @Operation(summary = "Toggle recurring charge active/inactive")
    public RecurringChargeResponse toggleRecurringCharge(@AuthenticationPrincipal UUID userId,
                                          @PathVariable UUID id) {
        var charge = recurringChargeService.toggleCharge(userId, id);
        return toResponse(charge);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a recurring charge")
    public void deleteRecurringCharge(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        recurringChargeService.deleteCharge(userId, id);
    }

    private RecurringChargeResponse toResponse(RecurringCharge charge) {
        long monthlyCents = RecurringChargeService.monthlyCostCents(charge);
        long annualCents = monthlyCents * 12;

        return new RecurringChargeResponse(
            charge.id(),
            charge.name(),
            charge.description(),
            BigDecimal.valueOf(charge.amountCents()).movePointLeft(2),
            mapFrequencyToFrench(charge.frequency()),
            charge.dayOfMonth(),
            charge.monthOfYear(),
            charge.categoryId(),
            charge.accountId(),
            charge.active(),
            charge.nextOccurrenceDate(),
            BigDecimal.valueOf(monthlyCents).movePointLeft(2),
            BigDecimal.valueOf(annualCents).movePointLeft(2),
            charge.notes()
        );
    }

    private String mapFrequencyToFrench(Frequency frequency) {
        return switch (frequency) {
            case MONTHLY -> "mensuel";
            case QUARTERLY -> "trimestriel";
            case SEMI_ANNUAL -> "semestriel";
            case ANNUAL -> "annuel";
        };
    }

    private Frequency parseFrequency(String frenchFrequency) {
        return switch (frenchFrequency) {
            case "mensuel" -> Frequency.MONTHLY;
            case "trimestriel" -> Frequency.QUARTERLY;
            case "semestriel" -> Frequency.SEMI_ANNUAL;
            case "annuel" -> Frequency.ANNUAL;
            default -> throw new ValidationException("INVALID_FREQUENCY",
                "Frequency must be: mensuel, trimestriel, semestriel, or annuel");
        };
    }
}
