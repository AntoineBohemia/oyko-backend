package com.oyko.account.presentation.rest;

import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.entity.AccountType;
import com.oyko.account.domain.service.AccountService;
import com.oyko.account.presentation.api.request.CreateAccountRequest;
import com.oyko.account.presentation.api.request.UpdateAccountRequest;
import com.oyko.account.presentation.api.response.AccountResponse;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountResource {

    private final AccountService accountService;

    public AccountResource(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    @Operation(summary = "List all user accounts")
    public List<AccountResponse> listAccounts(@AuthenticationPrincipal UUID userId) {
        return accountService.listAccounts(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a manual account")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Account created"),
        @ApiResponse(responseCode = "400", description = "Validation error")
    })
    public AccountResponse createAccount(@AuthenticationPrincipal UUID userId,
                                  @Valid @RequestBody CreateAccountRequest request) {
        var account = accountService.createAccount(
            userId, request.nom(), request.banque(), request.type(), request.solde());
        return toResponse(account);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an account")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account updated"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse updateAccount(@AuthenticationPrincipal UUID userId,
                                  @PathVariable UUID id,
                                  @Valid @RequestBody UpdateAccountRequest request) {
        var account = accountService.updateAccount(
            userId, id, request.nom(), request.banque(), request.type(), request.solde());
        return toResponse(account);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an account")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Account deleted"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public void deleteAccount(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        accountService.deleteAccount(userId, id);
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
            account.id(),
            account.name(),
            account.bankName(),
            mapAccountTypeToFrench(account.accountType()),
            BigDecimal.valueOf(account.balanceCents()).movePointLeft(2),
            account.iban()
        );
    }

    private String mapAccountTypeToFrench(AccountType type) {
        return switch (type) {
            case CHECKING -> "courant";
            case SAVINGS -> "epargne";
            case CREDIT_CARD -> "carte_credit";
            case CASH -> "cash";
            case INVESTMENT -> "investissement";
            case LOAN -> "pret";
            case OTHER -> "autre";
        };
    }
}
