//controller//TransactionController
package com.ledgerlite.transaction_service.controller;

import com.ledgerlite.transaction_service.dto.TransactionResponse;
import com.ledgerlite.transaction_service.dto.TransferRequest;
import com.ledgerlite.transaction_service.entity.TransactionRecord;
import com.ledgerlite.transaction_service.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/transactions")
@Tag(name = "Transactions", description = "Operations related to money transfers")
public class TransactionController {

    private final TransactionService svc;

    public TransactionController(TransactionService svc) {
        this.svc = svc;
    }

    @PostMapping("/transfer")
    @Operation(summary = "Execute a money transfer", description = "Transfers money from one account to another with idempotency support")
    @ApiResponse(responseCode = "200", description = "Transfer initiated successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = TransactionResponse.class)))
    @ApiResponse(responseCode = "409", description = "Insufficient funds or conflict")
    @ApiResponse(responseCode = "500", description = "Transfer failed due to system error")
    public ResponseEntity<?> transfer(@Valid @RequestBody TransferRequest req) {
        TransactionRecord tx = svc.transfer(req);
        TransactionResponse resp = toResponse(tx);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID", description = "Retrieve transaction details by its unique identifier")
    @ApiResponse(responseCode = "200", description = "Transaction found",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = TransactionResponse.class)))
    @ApiResponse(responseCode = "404", description = "Transaction not found")
    public ResponseEntity<?> getTx(
        @Parameter(description = "Unique identifier of the transaction", required = true)
        @PathVariable UUID id) {
        return svc.findById(id).map(tx -> ResponseEntity.ok(toResponse(tx))).orElse(ResponseEntity.notFound().build());
    }

    private TransactionResponse toResponse(TransactionRecord tx) {
        TransactionResponse r = new TransactionResponse();
        r.setId(tx.getId());
        r.setIdempotencyKey(tx.getIdempotencyKey());
        r.setFromAccount(tx.getFromAccount());
        r.setToAccount(tx.getToAccount());
        r.setAmount(tx.getAmount());
        r.setStatus(tx.getStatus());
        r.setCreatedAt(tx.getCreatedAt());
        return r;
    }
}
