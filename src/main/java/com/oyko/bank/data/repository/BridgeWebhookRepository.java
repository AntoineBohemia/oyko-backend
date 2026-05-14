package com.oyko.bank.data.repository;

import com.oyko.bank.data.model.BridgeWebhookReceivedModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BridgeWebhookRepository extends JpaRepository<BridgeWebhookReceivedModel, UUID> {
}
