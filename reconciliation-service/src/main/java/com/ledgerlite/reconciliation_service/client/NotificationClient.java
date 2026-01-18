package com.ledgerlite.reconciliation_service.client;

import java.time.Instant;
import java.util.UUID;

public interface NotificationClient {

    void sendReconciliationIssueFound(UUID reportId, int mismatches, Instant runAt);
}
