package com.oyko.patrimony.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patrimony_assets")
@SQLRestriction("deleted_at IS NULL")
public class InvestmentModel {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "asset_type", nullable = false, length = 50)
    private String assetType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "purchase_amount_cents")
    private Long purchaseAmountCents;

    @Column(name = "current_value_cents", nullable = false)
    private long currentValueCents;

    @Column(length = 20)
    private String ticker;

    @Column(length = 100)
    private String platform;

    @Column(precision = 20, scale = 8)
    private BigDecimal quantity;

    @Column(name = "purchase_price_per_unit_cents")
    private Long purchasePricePerUnitCents;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected InvestmentModel() {
    }

    public InvestmentModel(UUID id, UUID userId, String name, String assetType, long currentValueCents) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.assetType = assetType;
        this.currentValueCents = currentValueCents;
        this.active = true;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAssetType() {
        return assetType;
    }

    public void setAssetType(String assetType) {
        this.assetType = assetType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public Long getPurchaseAmountCents() {
        return purchaseAmountCents;
    }

    public void setPurchaseAmountCents(Long purchaseAmountCents) {
        this.purchaseAmountCents = purchaseAmountCents;
    }

    public long getCurrentValueCents() {
        return currentValueCents;
    }

    public void setCurrentValueCents(long currentValueCents) {
        this.currentValueCents = currentValueCents;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public Long getPurchasePricePerUnitCents() {
        return purchasePricePerUnitCents;
    }

    public void setPurchasePricePerUnitCents(Long purchasePricePerUnitCents) {
        this.purchasePricePerUnitCents = purchasePricePerUnitCents;
    }

    public boolean isActive() {
        return active;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }
}
