package com.oyko.bank.infrastructure.mock;

import com.oyko.bank.domain.service.BankAggregatorClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "oyko.bank.provider", havingValue = "mock", matchIfMissing = true)
public class MockBankAggregatorClient implements BankAggregatorClient {

    @Override
    public String createConnectUrl(UUID userId, String userEmail, String callbackUrl) {
        return "https://mock-bank.oyko.space/connect?user=" + userId + "&callback=" + callbackUrl;
    }

    @Override
    public List<BankAccount> fetchAccounts(String accessToken) {
        return List.of(
            new BankAccount("mock-acc-1", "Compte Courant", "Banque Mock", "CHECKING", 345000L),
            new BankAccount("mock-acc-2", "Livret A", "Banque Mock", "SAVINGS", 1500000L)
        );
    }

    @Override
    public List<BankTransaction> fetchTransactions(String accessToken, String externalAccountId) {
        var transactions = new ArrayList<BankTransaction>();
        var today = LocalDate.now();

        for (int i = 0; i < 30; i++) {
            var date = today.minusDays(i * 3L);
            transactions.add(new BankTransaction(
                "mock-tx-" + externalAccountId + "-" + i,
                -(1000L + i * 500L),
                date,
                "Transaction mock #" + (i + 1),
                "Merchant " + (i + 1),
                "DEBIT"
            ));
        }

        return transactions;
    }
}
