package com.oyko.bank.presentation.rest;

import com.oyko.bank.domain.service.BankSyncService;
import com.oyko.bank.domain.service.WebhookService;
import com.oyko.bank.presentation.api.request.ConnectRequest;
import com.oyko.bank.presentation.api.response.ConnectResponse;
import com.oyko.bank.presentation.api.response.SyncResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/bank", produces = MediaType.APPLICATION_JSON_VALUE)
public class BankResource {

    private final BankSyncService bankSyncService;
    private final WebhookService webhookService;

    public BankResource(BankSyncService bankSyncService, WebhookService webhookService) {
        this.bankSyncService = bankSyncService;
        this.webhookService = webhookService;
    }

    @PostMapping("/connect")
    @Operation(summary = "Initiate bank connection")
    public ConnectResponse connectBank(@AuthenticationPrincipal UUID userId,
                                   @RequestBody ConnectRequest request) {
        var result = bankSyncService.connect(userId, request.callbackUrl());
        return new ConnectResponse(result.connectUrl(), result.connectionId());
    }

    @PostMapping("/sync")
    @Operation(summary = "Sync accounts and transactions from bank provider")
    public SyncResponse syncBank(@AuthenticationPrincipal UUID userId) {
        var result = bankSyncService.sync(userId);
        return new SyncResponse(result.accountsSynced(), result.transactionsImported(), result.provider());
    }

    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.OK)
    @SecurityRequirements(value = {})
    @Operation(summary = "Bridge webhook endpoint. Raw JSON body for HMAC signature verification.")
    public void receiveWebhook(@RequestHeader(value = "X-Bridge-Signature", required = false) String signature,
                        @RequestBody String body) {
        webhookService.processWebhook(signature, body);
    }
}
