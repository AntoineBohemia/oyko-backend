package com.oyko.bank.domain.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface BankAggregatorClient {

    String createConnectUrl(UUID userId, String userEmail, String callbackUrl);

    record AuthResult(String accessToken, Instant expiresAt) {}

    default AuthResult authenticate(UUID userId) {
        return null;
    }

    record BankAccount(String externalId, String name, String bankName, String type, long balanceCents) {
    }

    List<BankAccount> fetchAccounts(String accessToken);

    record BankTransaction(String externalId, long amountCents, LocalDate transactionDate,
                            String label, String counterpartyName, String type) {
    }

    List<BankTransaction> fetchTransactions(String accessToken, String externalAccountId);
}
