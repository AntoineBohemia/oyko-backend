package com.oyko.bank.domain.service;

import com.oyko.account.data.model.AccountModel;
import com.oyko.account.data.repository.AccountRepository;
import com.oyko.auth.data.repository.UserRepository;
import com.oyko.bank.data.model.BridgeConnectionModel;
import com.oyko.bank.data.repository.BridgeConnectionRepository;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.transaction.data.model.TransactionModel;
import com.oyko.transaction.data.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class BankSyncService {

    private static final Logger log = LoggerFactory.getLogger(BankSyncService.class);

    private final BankAggregatorClient bankClient;
    private final BridgeConnectionRepository connectionRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final String provider;

    public BankSyncService(BankAggregatorClient bankClient,
                            BridgeConnectionRepository connectionRepository,
                            AccountRepository accountRepository,
                            TransactionRepository transactionRepository,
                            UserRepository userRepository,
                            @Value("${oyko.bank.provider:mock}") String provider) {
        this.bankClient = bankClient;
        this.connectionRepository = connectionRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.provider = provider;
    }

    public record ConnectResult(String connectUrl, UUID connectionId) {
    }

    @Transactional
    public ConnectResult connect(UUID userId, String callbackUrl) {
        var user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        String connectUrl = bankClient.createConnectUrl(userId, user.getEmail(), callbackUrl);

        var connection = new BridgeConnectionModel(
            UUID.randomUUID(), userId, "item-" + UUID.randomUUID().toString().substring(0, 8), "ACTIVE");
        connection.setBankName(provider.equals("bridge") ? "Bridge" : "Banque Mock");
        connectionRepository.save(connection);

        return new ConnectResult(connectUrl, connection.getId());
    }

    public record SyncResult(int accountsSynced, int transactionsImported, String provider) {
    }

    @Transactional
    public SyncResult sync(UUID userId) {
        var connections = connectionRepository.findAllByUserId(userId);
        if (connections.isEmpty()) {
            return new SyncResult(0, 0, provider);
        }

        int accountsSynced = 0;
        int transactionsImported = 0;

        for (var connection : connections) {
            try {
                String accessToken = resolveAccessToken(userId, connection);
                var accounts = bankClient.fetchAccounts(accessToken);

                for (var bankAccount : accounts) {
                    try {
                        accessToken = resolveAccessToken(userId, connection);
                        var existing = accountRepository.findAllByUserId(userId).stream()
                            .filter(a -> bankAccount.externalId().equals(a.getExternalId()))
                            .findFirst();

                        AccountModel accountModel;
                        if (existing.isPresent()) {
                            accountModel = existing.get();
                            accountModel.setBalanceCents(bankAccount.balanceCents());
                            accountModel.setUpdatedAt(Instant.now());
                        } else {
                            accountModel = new AccountModel(
                                UUID.randomUUID(), userId, bankAccount.name(),
                                bankAccount.bankName(), bankAccount.type(), bankAccount.balanceCents());
                            accountModel.setExternalId(bankAccount.externalId());
                        }
                        accountRepository.save(accountModel);
                        accountRepository.flush();
                        accountsSynced++;

                        try {
                            var transactions = bankClient.fetchTransactions(accessToken, bankAccount.externalId());
                            for (var tx : transactions) {
                                if (transactionRepository.existsByAccountIdAndExternalId(accountModel.getId(), tx.externalId())) {
                                    continue;
                                }
                                var txModel = new TransactionModel(
                                    UUID.randomUUID(), accountModel.getId(), tx.amountCents(),
                                    tx.transactionDate(), tx.label(), tx.type());
                                txModel.setExternalId(tx.externalId());
                                txModel.setCounterpartyName(tx.counterpartyName());
                                transactionRepository.save(txModel);
                                transactionsImported++;
                            }
                        } catch (Exception e) {
                            log.error("Failed to fetch transactions for account {}: {}", bankAccount.externalId(), e.getMessage(), e);
                        }
                    } catch (Exception e) {
                        log.error("Failed to sync account {} ({}): {}", bankAccount.name(), bankAccount.externalId(), e.getMessage(), e);
                    }
                }

                connection.setLastSyncAt(Instant.now());
                connection.setLastSyncStatus("SUCCESS");
                connection.setUpdatedAt(Instant.now());
                connectionRepository.save(connection);
            } catch (Exception e) {
                log.error("Sync failed for connection {}: {}", connection.getId(), e.getMessage());
                connection.setLastSyncAt(Instant.now());
                connection.setLastSyncStatus("FAILED");
                connection.setLastErrorMessage(e.getMessage());
                connection.setUpdatedAt(Instant.now());
                connectionRepository.save(connection);
            }
        }

        return new SyncResult(accountsSynced, transactionsImported, provider);
    }

    private String resolveAccessToken(UUID userId, BridgeConnectionModel connection) {
        String existingToken = connection.getAccessTokenEncrypted();
        Instant expiresAt = connection.getTokenExpiresAt();

        if (existingToken != null && expiresAt != null && expiresAt.isAfter(Instant.now().plusSeconds(30))) {
            return existingToken;
        }

        var authResult = bankClient.authenticate(userId);
        if (authResult != null) {
            connection.setAccessTokenEncrypted(authResult.accessToken());
            connection.setTokenExpiresAt(authResult.expiresAt());
            connection.setUpdatedAt(Instant.now());
            connectionRepository.save(connection);
            return authResult.accessToken();
        }

        return existingToken;
    }
}
