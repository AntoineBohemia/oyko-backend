package com.oyko.patrimony.domain.service;

import com.oyko.patrimony.converter.InvestmentConverter;
import com.oyko.patrimony.data.model.InvestmentModel;
import com.oyko.patrimony.data.repository.InvestmentRepository;
import com.oyko.patrimony.domain.entity.AssetType;
import com.oyko.patrimony.domain.entity.Investment;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InvestmentService {

    private final InvestmentRepository investmentRepository;
    private final InvestmentConverter investmentConverter;

    public InvestmentService(InvestmentRepository investmentRepository, InvestmentConverter investmentConverter) {
        this.investmentRepository = investmentRepository;
        this.investmentConverter = investmentConverter;
    }

    @Transactional(readOnly = true)
    public List<Investment> listInvestments(UUID userId) {
        return investmentRepository.findAllByUserId(userId).stream()
            .map(investmentConverter::toDomain)
            .toList();
    }

    public Investment createInvestment(UUID userId, String name, AssetType assetType,
                                        String ticker, String platform, BigDecimal quantity,
                                        Long purchasePricePerUnitCents, Long purchaseAmountCents,
                                        long currentValueCents, LocalDate purchaseDate, String notes) {
        var model = new InvestmentModel(UUID.randomUUID(), userId, name, assetType.name(), currentValueCents);
        model.setTicker(ticker);
        model.setPlatform(platform);
        model.setQuantity(quantity);
        model.setPurchasePricePerUnitCents(purchasePricePerUnitCents);
        model.setPurchaseAmountCents(purchaseAmountCents);
        model.setPurchaseDate(purchaseDate);
        model.setNotes(notes);

        investmentRepository.save(model);
        return investmentConverter.toDomain(model);
    }

    public Investment updateInvestment(UUID userId, UUID investmentId, String name, AssetType assetType,
                                        String ticker, String platform, BigDecimal quantity,
                                        Long purchasePricePerUnitCents, Long purchaseAmountCents,
                                        Long currentValueCents, String notes) {
        var model = findOwnedInvestment(userId, investmentId);

        if (name != null) model.setName(name);
        if (assetType != null) model.setAssetType(assetType.name());
        if (ticker != null) model.setTicker(ticker);
        if (platform != null) model.setPlatform(platform);
        if (quantity != null) model.setQuantity(quantity);
        if (purchasePricePerUnitCents != null) model.setPurchasePricePerUnitCents(purchasePricePerUnitCents);
        if (purchaseAmountCents != null) model.setPurchaseAmountCents(purchaseAmountCents);
        if (currentValueCents != null) model.setCurrentValueCents(currentValueCents);
        if (notes != null) model.setNotes(notes);

        model.setUpdatedAt(Instant.now());
        investmentRepository.save(model);
        return investmentConverter.toDomain(model);
    }

    public void deleteInvestment(UUID userId, UUID investmentId) {
        var model = findOwnedInvestment(userId, investmentId);
        model.setDeletedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        investmentRepository.save(model);
    }

    public static long purchaseValueCents(Investment inv) {
        if (inv.quantity() != null && inv.purchasePricePerUnitCents() != null) {
            return inv.quantity().multiply(BigDecimal.valueOf(inv.purchasePricePerUnitCents())).longValue();
        }
        return inv.purchaseAmountCents() != null ? inv.purchaseAmountCents() : 0L;
    }

    private InvestmentModel findOwnedInvestment(UUID userId, UUID investmentId) {
        return investmentRepository.findByIdAndUserId(investmentId, userId)
            .orElseThrow(() -> new NotFoundException("INVESTMENT_NOT_FOUND", "Investment not found"));
    }
}
