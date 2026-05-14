package com.oyko.patrimony.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patrimony_liabilities")
@SQLRestriction("deleted_at IS NULL")
public class LiabilityModel {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "liability_type", nullable = false, length = 50)
    private String liabilityType;

    @Column(length = 200)
    private String lender;

    @Column(name = "initial_amount_cents", nullable = false)
    private long initialAmountCents;

    @Column(name = "current_amount_cents", nullable = false)
    private long currentAmountCents;

    @Column(name = "interest_rate_basis_points")
    private Integer interestRateBasisPoints;

    @Column(name = "monthly_payment_cents")
    private Long monthlyPaymentCents;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "day_of_month")
    private Integer dayOfMonth;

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

    protected LiabilityModel() {
    }

    public LiabilityModel(UUID id, UUID userId, String name, String liabilityType,
                           long initialAmountCents, long currentAmountCents) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.liabilityType = liabilityType;
        this.initialAmountCents = initialAmountCents;
        this.currentAmountCents = currentAmountCents;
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

    public String getLiabilityType() {
        return liabilityType;
    }

    public void setLiabilityType(String liabilityType) {
        this.liabilityType = liabilityType;
    }

    public String getLender() {
        return lender;
    }

    public void setLender(String lender) {
        this.lender = lender;
    }

    public long getInitialAmountCents() {
        return initialAmountCents;
    }

    public void setInitialAmountCents(long initialAmountCents) {
        this.initialAmountCents = initialAmountCents;
    }

    public long getCurrentAmountCents() {
        return currentAmountCents;
    }

    public void setCurrentAmountCents(long currentAmountCents) {
        this.currentAmountCents = currentAmountCents;
    }

    public Integer getInterestRateBasisPoints() {
        return interestRateBasisPoints;
    }

    public void setInterestRateBasisPoints(Integer interestRateBasisPoints) {
        this.interestRateBasisPoints = interestRateBasisPoints;
    }

    public Long getMonthlyPaymentCents() {
        return monthlyPaymentCents;
    }

    public void setMonthlyPaymentCents(Long monthlyPaymentCents) {
        this.monthlyPaymentCents = monthlyPaymentCents;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Integer getDayOfMonth() {
        return dayOfMonth;
    }

    public void setDayOfMonth(Integer dayOfMonth) {
        this.dayOfMonth = dayOfMonth;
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
