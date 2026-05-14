package com.oyko.bank.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bridge_webhooks_received")
public class BridgeWebhookReceivedModel {

    @Id
    private UUID id;

    @Column(name = "bridge_connection_id")
    private UUID bridgeConnectionId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "signature_valid", nullable = false)
    private boolean signatureValid;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "processing_error", columnDefinition = "TEXT")
    private String processingError;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected BridgeWebhookReceivedModel() {
    }

    public BridgeWebhookReceivedModel(UUID id, String eventType, String payload, boolean signatureValid) {
        this.id = id;
        this.eventType = eventType;
        this.payload = payload;
        this.signatureValid = signatureValid;
        this.receivedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getBridgeConnectionId() {
        return bridgeConnectionId;
    }

    public void setBridgeConnectionId(UUID bridgeConnectionId) {
        this.bridgeConnectionId = bridgeConnectionId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public boolean isSignatureValid() {
        return signatureValid;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
