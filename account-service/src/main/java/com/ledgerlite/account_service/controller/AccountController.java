// com.ledgerlite.account.controller.AccountController
package com.ledgerlite.account_service.controller;



import com.ledgerlite.account_service.dto.CreateAccountRequest;
import com.ledgerlite.account_service.entity.Account;
import com.ledgerlite.account_service.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.ledgerlite.account_service.dto.DebitCreditRequest;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
@Tag(name = "Accounts", description = "Operations related to account management")
public class AccountController {
    private final AccountService svc;
    public AccountController(AccountService svc){ this.svc = svc; }

    @PostMapping
    @Operation(summary = "Create a new account", description = "Creates a new account with initial balance and currency")
    @ApiResponse(responseCode = "201", description = "Account created successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "400", description = "Invalid account data")
    public ResponseEntity<?> create(@Valid @RequestBody CreateAccountRequest r) {
        Account a = svc.create(r.getOwnerName(), r.getInitialBalance(), r.getCurrency());
        return ResponseEntity.status(201).body(a);
    }

    @GetMapping
    @Operation(summary = "Get all accounts", description = "Retrieve a list of all accounts")
    @ApiResponse(responseCode = "200", description = "List of accounts",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = Account[].class)))
    public ResponseEntity<?> getAllAccounts() {
        return ResponseEntity.ok(svc.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get account by ID", description = "Retrieve account details by its unique identifier")
    @ApiResponse(responseCode = "200", description = "Account found",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found")
    public ResponseEntity<?> get(
        @Parameter(description = "Unique identifier of the account", required = true)
        @PathVariable UUID id) {
        return svc.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/balance")
    @Operation(summary = "Get account balance", description = "Retrieve the current balance of an account")
    @ApiResponse(responseCode = "200", description = "Account balance retrieved",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(type = "object", example = "{\"balance\": 1000.00}")))
    @ApiResponse(responseCode = "404", description = "Account not found")
    public ResponseEntity<?> balance(
        @Parameter(description = "Unique identifier of the account", required = true)
        @PathVariable UUID id) {
        return ResponseEntity.ok(svc.getBalance(id));
    }

    // internal endpoints for transaction service
    @PostMapping("/{id}/debit")
    @Operation(summary = "Debit from account", description = "Internal endpoint for debiting money from an account")
    @ApiResponse(responseCode = "200", description = "Debit successful")
    @ApiResponse(responseCode = "409", description = "Insufficient funds or conflict")
    @ApiResponse(responseCode = "500", description = "Internal server error")
    public ResponseEntity<?> debit(
        @Parameter(description = "Unique identifier of the account", required = true)
        @PathVariable UUID id, 
        @Valid @RequestBody DebitCreditRequest req) {
        svc.debit(id, req.getTransactionId(), req.getAmount());
        return ResponseEntity.ok().body("DEBIT_OK");
    }

    @PostMapping("/{id}/credit")
    @Operation(summary = "Credit to account", description = "Internal endpoint for crediting money to an account")
    @ApiResponse(responseCode = "200", description = "Credit successful")
    @ApiResponse(responseCode = "500", description = "Internal server error")
    public ResponseEntity<?> credit(
        @Parameter(description = "Unique identifier of the account", required = true)
        @PathVariable UUID id, 
        @Valid @RequestBody DebitCreditRequest req) {
        svc.credit(id, req.getTransactionId(), req.getAmount());
        return ResponseEntity.ok().body("CREDIT_OK");
    }
}
