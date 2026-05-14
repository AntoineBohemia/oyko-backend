package com.oyko.patrimony.presentation.rest;

import com.oyko.patrimony.domain.entity.AssetType;
import com.oyko.patrimony.domain.entity.Investment;
import com.oyko.patrimony.domain.service.InvestmentService;
import com.oyko.patrimony.presentation.api.request.CreateInvestmentRequest;
import com.oyko.patrimony.presentation.api.request.UpdateInvestmentRequest;
import com.oyko.patrimony.presentation.api.response.InvestmentListResponse;
import com.oyko.patrimony.presentation.api.response.InvestmentResponse;
import com.oyko.shared.exception.ValidationException;
import io.swagger.v3.oas.annotations.Operation;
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
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "/api/v1/investments", produces = MediaType.APPLICATION_JSON_VALUE)
public class InvestmentResource {

    private final InvestmentService investmentService;

    public InvestmentResource(InvestmentService investmentService) {
        this.investmentService = investmentService;
    }

    @GetMapping
    @Operation(summary = "List investments with totals and type breakdown")
    public InvestmentListResponse listInvestments(@AuthenticationPrincipal UUID userId) {
        var investments = investmentService.listInvestments(userId);
        var responses = investments.stream().map(this::toResponse).toList();

        long totalCurrentCents = investments.stream().mapToLong(Investment::currentValueCents).sum();
        long totalInvestedCents = investments.stream().mapToLong(InvestmentService::purchaseValueCents).sum();
        long gainCents = totalCurrentCents - totalInvestedCents;
        BigDecimal gainPercent = totalInvestedCents != 0
            ? BigDecimal.valueOf(gainCents).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalInvestedCents), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        var breakdown = investments.stream()
            .collect(Collectors.groupingBy(Investment::assetType,
                Collectors.summingLong(Investment::currentValueCents)))
            .entrySet().stream()
            .map(e -> new InvestmentListResponse.TypeBreakdown(
                mapAssetTypeToFrench(e.getKey()),
                BigDecimal.valueOf(e.getValue()).movePointLeft(2),
                totalCurrentCents != 0
                    ? BigDecimal.valueOf(e.getValue()).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalCurrentCents), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO
            ))
            .toList();

        return new InvestmentListResponse(
            responses,
            new InvestmentListResponse.Totals(
                BigDecimal.valueOf(totalCurrentCents).movePointLeft(2),
                BigDecimal.valueOf(totalInvestedCents).movePointLeft(2),
                BigDecimal.valueOf(gainCents).movePointLeft(2),
                gainPercent
            ),
            breakdown
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an investment")
    public InvestmentResponse createInvestment(@AuthenticationPrincipal UUID userId,
                                     @Valid @RequestBody CreateInvestmentRequest request) {
        AssetType type = parseAssetType(request.type());
        Long purchasePricePerUnitCents = request.prixAchatUnitaire() != null
            ? request.prixAchatUnitaire().movePointRight(2).longValueExact() : null;
        Long purchaseAmountCents = request.montantAchat() != null
            ? request.montantAchat().movePointRight(2).longValueExact() : null;
        long currentValueCents = request.prixActuel().movePointRight(2).longValueExact();

        var inv = investmentService.createInvestment(
            userId, request.nom(), type, request.ticker(), request.plateforme(),
            request.quantite(), purchasePricePerUnitCents, purchaseAmountCents,
            currentValueCents, request.dateAchat(), request.notes());
        return toResponse(inv);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an investment")
    public InvestmentResponse updateInvestment(@AuthenticationPrincipal UUID userId,
                                     @PathVariable UUID id,
                                     @Valid @RequestBody UpdateInvestmentRequest request) {
        AssetType type = request.type() != null ? parseAssetType(request.type()) : null;
        Long purchasePricePerUnitCents = request.prixAchatUnitaire() != null
            ? request.prixAchatUnitaire().movePointRight(2).longValueExact() : null;
        Long purchaseAmountCents = request.montantAchat() != null
            ? request.montantAchat().movePointRight(2).longValueExact() : null;
        Long currentValueCents = request.prixActuel() != null
            ? request.prixActuel().movePointRight(2).longValueExact() : null;

        var inv = investmentService.updateInvestment(
            userId, id, request.nom(), type, request.ticker(), request.plateforme(),
            request.quantite(), purchasePricePerUnitCents, purchaseAmountCents,
            currentValueCents, request.notes());
        return toResponse(inv);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an investment")
    public void deleteInvestment(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        investmentService.deleteInvestment(userId, id);
    }

    private InvestmentResponse toResponse(Investment inv) {
        long purchaseCents = InvestmentService.purchaseValueCents(inv);
        long gainCents = inv.currentValueCents() - purchaseCents;
        BigDecimal gainPercent = purchaseCents != 0
            ? BigDecimal.valueOf(gainCents).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(purchaseCents), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        return new InvestmentResponse(
            inv.id(),
            inv.name(),
            inv.ticker(),
            mapAssetTypeToFrench(inv.assetType()),
            inv.platform(),
            inv.quantity(),
            inv.purchasePricePerUnitCents() != null
                ? BigDecimal.valueOf(inv.purchasePricePerUnitCents()).movePointLeft(2) : null,
            BigDecimal.valueOf(inv.currentValueCents()).movePointLeft(2),
            BigDecimal.valueOf(purchaseCents).movePointLeft(2),
            BigDecimal.valueOf(gainCents).movePointLeft(2),
            gainPercent,
            inv.purchaseDate(),
            inv.notes()
        );
    }

    private String mapAssetTypeToFrench(AssetType type) {
        return switch (type) {
            case REAL_ESTATE -> "immobilier";
            case STOCK -> "actions";
            case ETF -> "etf";
            case CRYPTO -> "crypto";
            case BOND -> "obligations";
            case FUND -> "fonds";
            case LIFE_INSURANCE -> "assurance_vie";
            case SAVINGS -> "epargne";
            case OTHER -> "autre";
        };
    }

    private AssetType parseAssetType(String frenchType) {
        return switch (frenchType) {
            case "immobilier" -> AssetType.REAL_ESTATE;
            case "actions" -> AssetType.STOCK;
            case "etf" -> AssetType.ETF;
            case "crypto" -> AssetType.CRYPTO;
            case "obligations" -> AssetType.BOND;
            case "fonds" -> AssetType.FUND;
            case "assurance_vie" -> AssetType.LIFE_INSURANCE;
            case "epargne" -> AssetType.SAVINGS;
            case "autre" -> AssetType.OTHER;
            default -> throw new ValidationException("INVALID_ASSET_TYPE",
                "Type must be: immobilier, actions, etf, crypto, obligations, fonds, assurance_vie, epargne, or autre");
        };
    }
}
