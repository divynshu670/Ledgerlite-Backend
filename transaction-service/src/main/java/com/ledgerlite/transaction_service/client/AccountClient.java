package com.ledgerlite.transaction_service.client;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountClient {

    BigDecimal getBalance(UUID accountId);

    void debit(UUID accountId, UUID transactionId, BigDecimal amount);

    void credit(UUID accountId, UUID transactionId, BigDecimal amount);
}
