//repository/AccountRepository
package com.ledgerlite.account_service.repository;

import com.ledgerlite.account_service.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> { }

