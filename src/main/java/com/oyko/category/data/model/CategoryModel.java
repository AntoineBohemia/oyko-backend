package com.oyko.category.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transaction_categories")
public class CategoryModel {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 50)
    private String icon;

    @Column(length = 7)
    private String color;

    @Column(name = "is_income", nullable = false)
    private boolean income;

    @Column(name = "is_system", nullable = false)
    private boolean system;

    @Column(name = "monthly_budget_cents")
    private Long monthlyBudgetCents;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CategoryModel() {
    }

    public CategoryModel(UUID id, UUID userId, String name, String icon, String color,
                          boolean income, Long monthlyBudgetCents, int sortOrder) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.income = income;
        this.system = false;
        this.monthlyBudgetCents = monthlyBudgetCents;
        this.sortOrder = sortOrder;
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

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public boolean isIncome() {
        return income;
    }

    public boolean isSystem() {
        return system;
    }

    public Long getMonthlyBudgetCents() {
        return monthlyBudgetCents;
    }

    public void setMonthlyBudgetCents(Long monthlyBudgetCents) {
        this.monthlyBudgetCents = monthlyBudgetCents;
    }

    public int getSortOrder() {
        return sortOrder;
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
}
