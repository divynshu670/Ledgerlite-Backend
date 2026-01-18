package com.ledgerlite.transaction_service.client;

import java.math.BigDecimal;
import java.util.UUID;

public interface LedgerClient {

    void writeTransferEntries(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount);

    void writeReversingEntries(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount);
}
