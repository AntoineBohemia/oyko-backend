package com.oyko.bank;

import com.oyko.bank.infrastructure.mock.MockBankAggregatorClient;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MockBankAggregatorClientTest {

    private final MockBankAggregatorClient client = new MockBankAggregatorClient();

    @Test
    void shouldGenerateConnectUrl() {
        var url = client.createConnectUrl(UUID.randomUUID(), "test@example.com", "https://callback.test");
        assertThat(url).startsWith("https://mock-bank.oyko.space/connect");
        assertThat(url).contains("callback=https://callback.test");
    }

    @Test
    void shouldFetchTwoAccounts() {
        var accounts = client.fetchAccounts("fake-token");
        assertThat(accounts).hasSize(2);
        assertThat(accounts.getFirst().name()).isEqualTo("Compte Courant");
    }

    @Test
    void shouldFetch30Transactions() {
        var transactions = client.fetchTransactions("fake-token", "mock-acc-1");
        assertThat(transactions).hasSize(30);
        assertThat(transactions.getFirst().externalId()).startsWith("mock-tx-");
        assertThat(transactions.getFirst().amountCents()).isLessThan(0);
    }
}
