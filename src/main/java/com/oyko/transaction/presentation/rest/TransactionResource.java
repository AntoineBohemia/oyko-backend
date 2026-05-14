package com.oyko.transaction.presentation.rest;

import com.oyko.account.domain.service.AccountService;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.transaction.domain.entity.Transaction;
import com.oyko.transaction.domain.entity.TransactionType;
import com.oyko.transaction.domain.service.TransactionService;
import com.oyko.transaction.presentation.api.request.BulkDeleteRequest;
import com.oyko.transaction.presentation.api.request.CreateTransactionRequest;
import com.oyko.transaction.presentation.api.request.ImportTransactionsRequest;
import com.oyko.transaction.presentation.api.request.UpdateTransactionRequest;
import com.oyko.transaction.presentation.api.response.ImportResponse;
import com.oyko.transaction.presentation.api.response.TransactionListResponse;
import com.oyko.transaction.presentation.api.response.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "/api/v1/transactions", produces = MediaType.APPLICATION_JSON_VALUE)
public class TransactionResource {

    private final TransactionService transactionService;
    private final AccountService accountService;
    private final CategoryService categoryService;

    public TransactionResource(TransactionService transactionService,
                                AccountService accountService,
                                CategoryService categoryService) {
        this.transactionService = transactionService;
        this.accountService = accountService;
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List transactions with pagination and filters")
    public TransactionListResponse listTransactions(@AuthenticationPrincipal UUID userId,
                                        @RequestParam(required = false) String period,
                                        @RequestParam(required = false) LocalDate startDate,
                                        @RequestParam(required = false) LocalDate endDate,
                                        @RequestParam(required = false) UUID category,
                                        @RequestParam(required = false) UUID account,
                                        @RequestParam(required = false) String search,
                                        @RequestParam(defaultValue = "20") int limit,
                                        @RequestParam(defaultValue = "0") int offset) {
        var result = transactionService.listTransactions(
            userId, period, startDate, endDate, category, account, search, limit, offset);

        var accounts = accountService.listAccounts(userId).stream()
            .collect(Collectors.toMap(a -> a.id(), a -> a.name()));
        var categories = categoryService.listCategories(userId).stream()
            .collect(Collectors.toMap(c -> c.id(), c -> c));

        var responses = result.transactions().stream()
            .map(t -> toResponse(t, accounts, categories))
            .toList();

        return new TransactionListResponse(responses, result.total(), result.limit(), result.offset());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a transaction")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Transaction created"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "404", description = "Account or category not found")
    })
    public TransactionResponse createTransaction(@AuthenticationPrincipal UUID userId,
                                      @Valid @RequestBody CreateTransactionRequest request) {
        long amountCents = request.montant().movePointRight(2).longValueExact();

        var tx = transactionService.createTransaction(
            userId, request.compteId(), amountCents, request.dateTransaction(),
            request.description(), request.type(), request.categorieId(),
            request.contrepartie(), request.notes());

        return toResponseSimple(userId, tx);
    }

    @PostMapping("/import")
    @Operation(summary = "Batch import transactions with idempotency via external_id")
    public ImportResponse importTransactions(@AuthenticationPrincipal UUID userId,
                                             @Valid @RequestBody ImportTransactionsRequest request) {
        var entries = request.transactions().stream()
            .map(t -> new TransactionService.ImportEntry(
                t.externalId(),
                t.montant().movePointRight(2).longValueExact(),
                t.dateTransaction(),
                t.description(),
                t.type(),
                t.categorieId(),
                t.contrepartie()
            ))
            .toList();

        var result = transactionService.importTransactions(userId, request.compteId(), entries);
        return new ImportResponse(result.imported(), result.skipped());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update transaction category")
    public TransactionResponse updateTransaction(@AuthenticationPrincipal UUID userId,
                                      @PathVariable UUID id,
                                      @Valid @RequestBody UpdateTransactionRequest request) {
        var tx = transactionService.updateTransaction(userId, id, request.categorieId());
        return toResponseSimple(userId, tx);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Soft delete a transaction")
    public void deleteTransaction(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        transactionService.deleteTransaction(userId, id);
    }

    @PostMapping("/bulk-delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Bulk soft delete transactions")
    public void bulkDeleteTransactions(@AuthenticationPrincipal UUID userId,
                           @Valid @RequestBody BulkDeleteRequest request) {
        transactionService.bulkDeleteTransactions(userId, request.ids());
    }

    private TransactionResponse toResponseSimple(UUID userId, Transaction tx) {
        var accounts = accountService.listAccounts(userId).stream()
            .collect(Collectors.toMap(a -> a.id(), a -> a.name()));
        var categories = categoryService.listCategories(userId).stream()
            .collect(Collectors.toMap(c -> c.id(), c -> c));
        return toResponse(tx, accounts, categories);
    }

    private TransactionResponse toResponse(Transaction tx,
                                            Map<UUID, String> accountNames,
                                            Map<UUID, com.oyko.category.domain.entity.Category> categories) {
        String catName = null;
        String catIcon = null;
        if (tx.categoryId() != null && categories.containsKey(tx.categoryId())) {
            var cat = categories.get(tx.categoryId());
            catName = cat.name();
            catIcon = cat.icon();
        }

        return new TransactionResponse(
            tx.id(),
            tx.label(),
            BigDecimal.valueOf(tx.amountCents()).movePointLeft(2),
            tx.transactionDate(),
            tx.categoryId(),
            catName,
            catIcon,
            tx.accountId(),
            accountNames.getOrDefault(tx.accountId(), null),
            mapTransactionType(tx),
            tx.counterpartyName(),
            tx.pending(),
            tx.recurring(),
            tx.notes()
        );
    }

    private String mapTransactionType(Transaction tx) {
        if (tx.transactionType() == TransactionType.RECURRING) return "fixe";
        if (tx.transactionType() == TransactionType.TRANSFER) return "virement";
        if (tx.amountCents() < 0) return "depense";
        if (tx.amountCents() > 0) return "revenu";
        return "autre";
    }
}
