//repository/AccountUpdateRepository
package com.ledgerlite.account_service.repository;

import com.ledgerlite.account_service.entity.AccountUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AccountUpdateRepository extends JpaRepository<AccountUpdate, UUID> {
    Optional<AccountUpdate> findByTransactionId(UUID transactionId);
}
