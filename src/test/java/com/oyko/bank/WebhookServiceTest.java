package com.oyko.bank;

import com.oyko.bank.data.repository.BridgeWebhookRepository;
import com.oyko.bank.domain.service.WebhookService;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WebhookServiceTest {

    private final BridgeWebhookRepository repository = mock(BridgeWebhookRepository.class);

    @Test
    void shouldValidateCorrectSignature() throws Exception {
        String secret = "test-webhook-secret";
        var service = new WebhookService(repository, secret);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String body = "{\"event\":\"sync.completed\"}";
        String signature = computeHmac(secret, body);

        service.processWebhook(signature, body);
        // No exception = success
    }

    @Test
    void shouldRejectInvalidSignature() {
        String secret = "test-webhook-secret";
        var service = new WebhookService(repository, secret);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> service.processWebhook("invalid-signature", "{\"event\":\"test\"}"))
            .hasMessageContaining("Invalid webhook signature");
    }

    @Test
    void shouldRejectNullSignature() {
        var service = new WebhookService(repository, "secret");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> service.processWebhook(null, "{\"event\":\"test\"}"))
            .hasMessageContaining("Invalid webhook signature");
    }

    private String computeHmac(String secret, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
