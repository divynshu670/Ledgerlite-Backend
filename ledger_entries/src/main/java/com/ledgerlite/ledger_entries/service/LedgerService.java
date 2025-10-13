//service/LedgerService.java
package com.ledgerlite.ledger_entries.service;


import com.ledgerlite.ledger_entries.dto.LedgerEntryDto;
import com.ledgerlite.ledger_entries.entity.LedgerEntry;
import com.ledgerlite.ledger_entries.repository.LedgerEntryRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LedgerService {

    private final LedgerEntryRepository repo;

    public LedgerService(LedgerEntryRepository repo) {
        this.repo = repo;
    }

    /**
     * Validates that the signed sum of entries equals zero (CREDIT positive, DEBIT negative)
     * and writes entries atomically. If transactionId already has entries, returns existing entries (idempotent).
     */
    @Transactional
    public List<LedgerEntry> writeEntries(LedgerEntryDto dto) {
        if (dto == null || CollectionUtils.isEmpty(dto.getEntries())) {
            throw new IllegalArgumentException("entries required");
        }

        UUID txId = dto.getTransactionId() == null ? UUID.randomUUID() : dto.getTransactionId();

        // If entries already exist for txId -> idempotent behavior: return existing
        List<LedgerEntry> existing = repo.findByTransactionId(txId);
        if (existing != null && !existing.isEmpty()) {
            return existing;
        }

        // compute signed total: DEBIT -> -amount; CREDIT -> +amount
        BigDecimal total = dto.getEntries().stream()
                .map(e -> {
                    String t = e.getType();
                    BigDecimal amt = e.getAmount();
                    if (t == null) throw new IllegalArgumentException("entry.type required");
                    if ("DEBIT".equalsIgnoreCase(t)) return amt.negate();
                    if ("CREDIT".equalsIgnoreCase(t)) return amt;
                    throw new IllegalArgumentException("entry.type must be DEBIT or CREDIT");
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("Entries must sum to zero");
        }

        // persist all entries
        List<LedgerEntry> saved = dto.getEntries().stream().map(e -> {
            return LedgerEntry.builder()
                    .id(UUID.randomUUID())
                    .transactionId(txId)
                    .accountId(e.getAccountId())
                    .amount(e.getAmount())
                    .type(e.getType().toUpperCase())
                    .createdAt(Instant.now())
                    .build();
        }).collect(Collectors.toList());

        // Save all inside same transaction
        return repo.saveAll(saved);
    }

    public List<LedgerEntry> entriesByTransaction(UUID txId) {
        return repo.findByTransactionId(txId);
    }

    public List<LedgerEntry> entriesByAccount(UUID accountId) {
        return repo.findByAccountIdOrderByCreatedAtDesc(accountId);
    }
}
