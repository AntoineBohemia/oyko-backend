package com.oyko.recurring.domain.service;

import com.oyko.recurring.converter.RecurringChargeConverter;
import com.oyko.recurring.data.model.RecurringChargeModel;
import com.oyko.recurring.data.repository.RecurringChargeRepository;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.entity.RecurringCharge;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RecurringChargeService {

    private final RecurringChargeRepository recurringChargeRepository;
    private final RecurringChargeConverter recurringChargeConverter;

    public RecurringChargeService(RecurringChargeRepository recurringChargeRepository,
                                   RecurringChargeConverter recurringChargeConverter) {
        this.recurringChargeRepository = recurringChargeRepository;
        this.recurringChargeConverter = recurringChargeConverter;
    }

    @Transactional(readOnly = true)
    public List<RecurringCharge> listCharges(UUID userId) {
        return recurringChargeRepository.findAllByUserId(userId).stream()
            .map(recurringChargeConverter::toDomain)
            .toList();
    }

    public RecurringCharge createCharge(UUID userId, String name, String description,
                                         long amountCents, Frequency frequency,
                                         Integer dayOfMonth, Integer monthOfYear,
                                         UUID categoryId, UUID accountId,
                                         LocalDate startDate, LocalDate endDate, String notes) {
        var model = new RecurringChargeModel(UUID.randomUUID(), userId, name, amountCents, frequency.name());
        model.setDescription(description);
        model.setDayOfMonth(dayOfMonth);
        model.setMonthOfYear(monthOfYear);
        model.setCategoryId(categoryId);
        model.setAccountId(accountId);
        model.setStartDate(startDate);
        model.setEndDate(endDate);
        model.setNotes(notes);

        LocalDate nextOccurrence = NextOccurrenceCalculator.calculate(
            frequency, dayOfMonth, monthOfYear, LocalDate.now());
        model.setNextOccurrenceDate(nextOccurrence);

        recurringChargeRepository.save(model);
        return recurringChargeConverter.toDomain(model);
    }

    public RecurringCharge updateCharge(UUID userId, UUID chargeId, String name, String description,
                                         Long amountCents, Frequency frequency,
                                         Integer dayOfMonth, Integer monthOfYear,
                                         UUID categoryId, UUID accountId, String notes) {
        var model = findOwnedCharge(userId, chargeId);

        if (name != null) model.setName(name);
        if (description != null) model.setDescription(description);
        if (amountCents != null) model.setAmountCents(amountCents);
        if (frequency != null) model.setFrequency(frequency.name());
        if (dayOfMonth != null) model.setDayOfMonth(dayOfMonth);
        if (monthOfYear != null) model.setMonthOfYear(monthOfYear);
        if (categoryId != null) model.setCategoryId(categoryId);
        if (accountId != null) model.setAccountId(accountId);
        if (notes != null) model.setNotes(notes);

        Frequency freq = Frequency.valueOf(model.getFrequency());
        LocalDate nextOccurrence = NextOccurrenceCalculator.calculate(
            freq, model.getDayOfMonth(), model.getMonthOfYear(), LocalDate.now());
        model.setNextOccurrenceDate(nextOccurrence);

        model.setUpdatedAt(Instant.now());
        recurringChargeRepository.save(model);
        return recurringChargeConverter.toDomain(model);
    }

    public RecurringCharge toggleCharge(UUID userId, UUID chargeId) {
        var model = findOwnedCharge(userId, chargeId);
        model.setActive(!model.isActive());
        model.setUpdatedAt(Instant.now());
        recurringChargeRepository.save(model);
        return recurringChargeConverter.toDomain(model);
    }

    public void deleteCharge(UUID userId, UUID chargeId) {
        var model = findOwnedCharge(userId, chargeId);
        model.setDeletedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        recurringChargeRepository.save(model);
    }

    public static long monthlyCostCents(RecurringCharge charge) {
        return switch (charge.frequency()) {
            case MONTHLY -> charge.amountCents();
            case QUARTERLY -> charge.amountCents() / 3;
            case SEMI_ANNUAL -> charge.amountCents() / 6;
            case ANNUAL -> charge.amountCents() / 12;
        };
    }

    private RecurringChargeModel findOwnedCharge(UUID userId, UUID chargeId) {
        return recurringChargeRepository.findByIdAndUserId(chargeId, userId)
            .orElseThrow(() -> new NotFoundException("RECURRING_CHARGE_NOT_FOUND", "Recurring charge not found"));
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
