package com.oyko.patrimony.domain.service;

import com.oyko.patrimony.converter.LiabilityConverter;
import com.oyko.patrimony.data.model.LiabilityModel;
import com.oyko.patrimony.data.repository.LiabilityRepository;
import com.oyko.patrimony.domain.entity.Liability;
import com.oyko.patrimony.domain.entity.LiabilityType;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LiabilityService {

    private final LiabilityRepository liabilityRepository;
    private final LiabilityConverter liabilityConverter;

    public LiabilityService(LiabilityRepository liabilityRepository, LiabilityConverter liabilityConverter) {
        this.liabilityRepository = liabilityRepository;
        this.liabilityConverter = liabilityConverter;
    }

    @Transactional(readOnly = true)
    public List<Liability> listLiabilities(UUID userId) {
        return liabilityRepository.findAllByUserId(userId).stream()
            .map(liabilityConverter::toDomain)
            .toList();
    }

    public Liability createLiability(UUID userId, String name, LiabilityType liabilityType,
                                      String lender, long initialAmountCents, long currentAmountCents,
                                      Integer interestRateBasisPoints, Long monthlyPaymentCents,
                                      LocalDate startDate, LocalDate endDate, Integer dayOfMonth, String notes) {
        if (currentAmountCents > initialAmountCents) {
            throw new ValidationException("INCONSISTENT_AMOUNTS",
                "Current amount cannot exceed initial amount");
        }

        var model = new LiabilityModel(UUID.randomUUID(), userId, name, liabilityType.name(),
            initialAmountCents, currentAmountCents);
        model.setLender(lender);
        model.setInterestRateBasisPoints(interestRateBasisPoints);
        model.setMonthlyPaymentCents(monthlyPaymentCents);
        model.setStartDate(startDate);
        model.setEndDate(endDate);
        model.setDayOfMonth(dayOfMonth);
        model.setNotes(notes);

        liabilityRepository.save(model);
        return liabilityConverter.toDomain(model);
    }

    public Liability updateLiability(UUID userId, UUID liabilityId, String name, LiabilityType liabilityType,
                                      String lender, Long initialAmountCents, Long currentAmountCents,
                                      Integer interestRateBasisPoints, Long monthlyPaymentCents,
                                      Integer dayOfMonth, String notes) {
        var model = findOwnedLiability(userId, liabilityId);

        if (name != null) model.setName(name);
        if (liabilityType != null) model.setLiabilityType(liabilityType.name());
        if (lender != null) model.setLender(lender);
        if (initialAmountCents != null) model.setInitialAmountCents(initialAmountCents);
        if (currentAmountCents != null) model.setCurrentAmountCents(currentAmountCents);
        if (interestRateBasisPoints != null) model.setInterestRateBasisPoints(interestRateBasisPoints);
        if (monthlyPaymentCents != null) model.setMonthlyPaymentCents(monthlyPaymentCents);
        if (dayOfMonth != null) model.setDayOfMonth(dayOfMonth);
        if (notes != null) model.setNotes(notes);

        model.setUpdatedAt(Instant.now());
        liabilityRepository.save(model);
        return liabilityConverter.toDomain(model);
    }

    public void deleteLiability(UUID userId, UUID liabilityId) {
        var model = findOwnedLiability(userId, liabilityId);
        model.setDeletedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        liabilityRepository.save(model);
    }

    public static LocalDate calculateNextPayment(int dayOfMonth, LocalDate today) {
        int safeDay = Math.min(dayOfMonth, YearMonth.of(today.getYear(), today.getMonthValue()).lengthOfMonth());
        if (safeDay >= today.getDayOfMonth()) {
            return today.withDayOfMonth(safeDay);
        }
        var nextMonth = today.plusMonths(1);
        int safeDayNext = Math.min(dayOfMonth, YearMonth.of(nextMonth.getYear(), nextMonth.getMonthValue()).lengthOfMonth());
        return nextMonth.withDayOfMonth(safeDayNext);
    }

    private LiabilityModel findOwnedLiability(UUID userId, UUID liabilityId) {
        return liabilityRepository.findByIdAndUserId(liabilityId, userId)
            .orElseThrow(() -> new NotFoundException("LIABILITY_NOT_FOUND", "Liability not found"));
    }
}
