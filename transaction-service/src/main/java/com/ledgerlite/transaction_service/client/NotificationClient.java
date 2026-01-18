package com.ledgerlite.transaction_service.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface NotificationClient {

    void sendTransferCompleted(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount, Instant occurredAt);
}
