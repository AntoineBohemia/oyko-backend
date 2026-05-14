package com.oyko.bank.domain.service;

import com.oyko.bank.data.model.BridgeWebhookReceivedModel;
import com.oyko.bank.data.repository.BridgeWebhookRepository;
import com.oyko.shared.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Service
@Transactional
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final BridgeWebhookRepository webhookRepository;
    private final String webhookSecret;

    public WebhookService(BridgeWebhookRepository webhookRepository,
                           @Value("${oyko.bridge.client-secret:}") String webhookSecret) {
        this.webhookRepository = webhookRepository;
        this.webhookSecret = webhookSecret;
    }

    public void processWebhook(String signature, String body) {
        boolean valid = validateSignature(signature, body);

        var webhook = new BridgeWebhookReceivedModel(
            UUID.randomUUID(), "webhook", body, valid);
        webhookRepository.save(webhook);

        if (!valid) {
            log.warn("Invalid webhook signature");
            throw new ValidationException("INVALID_SIGNATURE", "Invalid webhook signature");
        }

        log.info("Webhook received and validated");
    }

    boolean validateSignature(String signature, String body) {
        if (signature == null || signature.isBlank() || webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(hash);
            return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            log.error("Error validating webhook signature", e);
            return false;
        }
    }
}
