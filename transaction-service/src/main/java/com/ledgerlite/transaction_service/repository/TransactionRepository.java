//repository//TransactionRepository
package com.ledgerlite.transaction_service.repository;

import com.ledgerlite.transaction_service.entity.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionRecord, UUID> {
    Optional<TransactionRecord> findByIdempotencyKey(String idempotencyKey);
    
    /**
     * Find all transactions by saga state for compensation retry
     */
    List<TransactionRecord> findBySagaState(String sagaState);
}
