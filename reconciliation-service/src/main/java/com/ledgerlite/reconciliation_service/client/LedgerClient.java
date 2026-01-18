package com.ledgerlite.reconciliation_service.client;

import com.ledgerlite.reconciliation_service.dto.LedgerEntryDto;

import java.util.List;
import java.util.UUID;

public interface LedgerClient {

    List<LedgerEntryDto> fetchLedgerEntriesForAccount(UUID accountId);
}
