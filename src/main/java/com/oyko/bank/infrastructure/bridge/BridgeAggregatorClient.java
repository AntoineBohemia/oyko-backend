package com.oyko.bank.infrastructure.bridge;

import com.oyko.bank.domain.service.BankAggregatorClient;
import com.oyko.shared.config.BridgeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "oyko.bank.provider", havingValue = "bridge")
public class BridgeAggregatorClient implements BankAggregatorClient {

    private static final Logger log = LoggerFactory.getLogger(BridgeAggregatorClient.class);
    private static final String BRIDGE_VERSION = "2025-01-15";

    private final BridgeProperties bridgeProperties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public BridgeAggregatorClient(BridgeProperties bridgeProperties) {
        this.bridgeProperties = bridgeProperties;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    @Override
    public String createConnectUrl(UUID userId, String userEmail, String callbackUrl) {
        ensureBridgeUser(userId);
        String accessToken = authenticate(userId).accessToken();

        String body = """
            {
              "callback_url": "%s",
              "user_email": "%s"
            }
            """.formatted(callbackUrl, userEmail);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(bridgeProperties.baseUrl() + "/aggregation/connect-sessions"))
            .header("Bridge-Version", BRIDGE_VERSION)
            .header("Client-Id", bridgeProperties.clientId())
            .header("Client-Secret", bridgeProperties.clientSecret())
            .header("Authorization", "Bearer " + accessToken)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .timeout(Duration.ofSeconds(30))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 201 && response.statusCode() != 200) {
                log.error("Bridge connect-sessions failed: status={}, body={}", response.statusCode(), response.body());
                throw new BridgeApiException("Failed to create connect session: HTTP " + response.statusCode());
            }

            JsonNode json = objectMapper.readTree(response.body());
            return json.get("url").asText();
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BridgeApiException("Failed to call Bridge connect-sessions API", e);
        }
    }

    private void ensureBridgeUser(UUID userId) {
        String body = """
            {
              "external_user_id": "%s"
            }
            """.formatted(userId.toString());

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(bridgeProperties.baseUrl() + "/aggregation/users"))
            .header("Bridge-Version", BRIDGE_VERSION)
            .header("Client-Id", bridgeProperties.clientId())
            .header("Client-Secret", bridgeProperties.clientSecret())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .timeout(Duration.ofSeconds(30))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 201 || response.statusCode() == 200 || response.statusCode() == 409) {
                log.debug("Bridge user ensured for userId={}", userId);
            } else {
                log.warn("Bridge user creation returned status={}, body={}", response.statusCode(), response.body());
            }
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BridgeApiException("Failed to create Bridge user", e);
        }
    }

    @Override
    public AuthResult authenticate(UUID userId) {
        String body = """
            {
              "external_user_id": "%s"
            }
            """.formatted(userId.toString());

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(bridgeProperties.baseUrl() + "/aggregation/authorization/token"))
            .header("Bridge-Version", BRIDGE_VERSION)
            .header("Client-Id", bridgeProperties.clientId())
            .header("Client-Secret", bridgeProperties.clientSecret())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .timeout(Duration.ofSeconds(30))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200 && response.statusCode() != 201) {
                log.error("Bridge authentication failed: status={}, body={}", response.statusCode(), response.body());
                throw new BridgeApiException("Failed to authenticate with Bridge: HTTP " + response.statusCode());
            }

            JsonNode json = objectMapper.readTree(response.body());
            String accessToken = json.get("access_token").asText();
            Instant expiresAt = Instant.parse(json.get("expires_at").asText());
            return new AuthResult(accessToken, expiresAt);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BridgeApiException("Failed to call Bridge authentication API", e);
        }
    }

    @Override
    public List<BankAccount> fetchAccounts(String accessToken) {
        List<BankAccount> allAccounts = new ArrayList<>();
        String url = bridgeProperties.baseUrl() + "/aggregation/accounts?limit=250";

        while (url != null) {
            HttpRequest request = buildGetRequest(url, accessToken);

            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    log.error("Bridge fetch accounts failed: status={}, body={}", response.statusCode(), response.body());
                    throw new BridgeApiException("Failed to fetch accounts: HTTP " + response.statusCode());
                }

                JsonNode json = objectMapper.readTree(response.body());
                JsonNode resources = json.get("resources");

                if (resources != null && resources.isArray()) {
                    for (JsonNode account : resources) {
                        String dataAccess = account.has("data_access") ? account.get("data_access").asText() : "enabled";
                        if (!"enabled".equals(dataAccess)) {
                            continue;
                        }

                        String externalId = account.get("id").asText();
                        String name = account.has("name") ? account.get("name").asText() : "Compte";
                        String type = account.has("type") ? account.get("type").asText() : "checking";

                        long balanceCents = 0;
                        if (account.has("balance") && !account.get("balance").isNull()) {
                            double balanceValue = account.get("balance").asDouble();
                            balanceCents = Math.round(balanceValue * 100);
                        }

                        String bankName = account.has("bank_name") ? account.get("bank_name").asText() : "Bridge";

                        allAccounts.add(new BankAccount(externalId, name, bankName, mapAccountType(type), balanceCents));
                    }
                }

                url = extractNextUrl(json);
            } catch (IOException | InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BridgeApiException("Failed to call Bridge accounts API", e);
            }
        }

        return allAccounts;
    }

    @Override
    public List<BankTransaction> fetchTransactions(String accessToken, String externalAccountId) {
        List<BankTransaction> allTransactions = new ArrayList<>();
        String url = bridgeProperties.baseUrl() + "/aggregation/transactions?account_ids=" + externalAccountId + "&limit=250";

        log.debug("Fetching transactions: url={}, token={}...", url, accessToken != null ? accessToken.substring(0, Math.min(20, accessToken.length())) : "null");

        while (url != null) {
            HttpRequest request = buildGetRequest(url, accessToken);

            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                log.debug("Bridge transactions response: status={}, bodyLength={}", response.statusCode(), response.body().length());
                if (response.statusCode() != 200) {
                    log.error("Bridge fetch transactions failed: status={}, body={}, url={}", response.statusCode(), response.body(), url);
                    throw new BridgeApiException("Failed to fetch transactions: HTTP " + response.statusCode());
                }

                JsonNode json = objectMapper.readTree(response.body());
                JsonNode resources = json.get("resources");

                if (resources != null && resources.isArray()) {
                    for (JsonNode tx : resources) {
                        if (tx.has("deleted") && tx.get("deleted").asBoolean()) {
                            continue;
                        }

                        String externalId = tx.get("id").asText();
                        double amount = tx.get("amount").asDouble();
                        long amountCents = Math.round(amount * 100);

                        String dateStr = tx.has("date") ? tx.get("date").asText() : null;
                        LocalDate transactionDate = dateStr != null ? LocalDate.parse(dateStr) : LocalDate.now();

                        String label = tx.has("clean_description") && !tx.get("clean_description").isNull()
                            ? tx.get("clean_description").asText()
                            : tx.has("provider_description") ? tx.get("provider_description").asText() : "";

                        String counterpartyName = tx.has("counterparty_name") && !tx.get("counterparty_name").isNull()
                            ? tx.get("counterparty_name").asText() : null;

                        String type = amount < 0 ? "DEBIT" : "CREDIT";

                        allTransactions.add(new BankTransaction(externalId, amountCents, transactionDate, label, counterpartyName, type));
                    }
                }

                url = extractNextUrl(json);
            } catch (IOException | InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BridgeApiException("Failed to call Bridge transactions API", e);
            }
        }

        return allTransactions;
    }

    private HttpRequest buildGetRequest(String url, String accessToken) {
        URI uri;
        if (url.startsWith("http")) {
            uri = URI.create(url);
        } else {
            String baseUrl = bridgeProperties.baseUrl().replaceAll("/v3$", "");
            uri = URI.create(baseUrl + url);
        }

        log.debug("GET request to: {}", uri);

        return HttpRequest.newBuilder()
            .uri(uri)
            .header("Bridge-Version", BRIDGE_VERSION)
            .header("Client-Id", bridgeProperties.clientId())
            .header("Client-Secret", bridgeProperties.clientSecret())
            .header("Authorization", "Bearer " + accessToken)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build();
    }

    private String extractNextUrl(JsonNode json) {
        if (json.has("pagination") && json.get("pagination").has("next_uri")) {
            JsonNode nextUri = json.get("pagination").get("next_uri");
            if (!nextUri.isNull() && !nextUri.asText().isBlank()) {
                return nextUri.asText();
            }
        }
        return null;
    }

    private String mapAccountType(String bridgeType) {
        if (bridgeType == null) return "OTHER";
        return switch (bridgeType.toLowerCase()) {
            case "checking" -> "CHECKING";
            case "savings" -> "SAVINGS";
            case "card", "credit_card" -> "CREDIT_CARD";
            case "loan" -> "LOAN";
            case "investment", "brokerage", "life_insurance" -> "INVESTMENT";
            default -> "OTHER";
        };
    }
}
