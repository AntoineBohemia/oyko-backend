package com.oyko.account.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@SQLRestriction("deleted_at IS NULL")
public class AccountModel {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "bridge_connection_id")
    private UUID bridgeConnectionId;

    @Column(name = "external_id", length = 255)
    private String externalId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "bank_name", length = 200)
    private String bankName;

    @Column(name = "account_type", nullable = false, length = 50)
    private String accountType;

    @Column(length = 34)
    private String iban;

    @Column(name = "balance_cents", nullable = false)
    private long balanceCents;

    @Column(name = "is_manual", nullable = false)
    private boolean manual;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected AccountModel() {
    }

    public AccountModel(UUID id, UUID userId, String name, String bankName, String accountType, long balanceCents) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.bankName = bankName;
        this.accountType = accountType;
        this.balanceCents = balanceCents;
        this.manual = true;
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

    public UUID getBridgeConnectionId() {
        return bridgeConnectionId;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getIban() {
        return iban;
    }

    public void setIban(String iban) {
        this.iban = iban;
    }

    public long getBalanceCents() {
        return balanceCents;
    }

    public void setBalanceCents(long balanceCents) {
        this.balanceCents = balanceCents;
    }

    public boolean isManual() {
        return manual;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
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
