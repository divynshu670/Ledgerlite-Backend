//service/AccountService
package com.ledgerlite.account_service.service;

import com.ledgerlite.account_service.entity.Account;
import com.ledgerlite.account_service.entity.AccountUpdate;
import com.ledgerlite.account_service.repository.AccountRepository;
import com.ledgerlite.account_service.repository.AccountUpdateRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final AccountUpdateRepository accountUpdateRepository;

    public AccountService(AccountRepository accountRepository, AccountUpdateRepository accountUpdateRepository) {
        this.accountRepository = accountRepository;
        this.accountUpdateRepository = accountUpdateRepository;
    }

    public Account create(String ownerName, BigDecimal initialBalance, String currency) {
        Account acct = Account.builder()
                .id(UUID.randomUUID())
                .ownerName(ownerName)
                .balance(initialBalance == null ? BigDecimal.ZERO : initialBalance)
                .currency(currency == null ? "INR" : currency)
                .createdAt(Instant.now())
                .status("ACTIVE")
                .build();
        return accountRepository.save(acct);
    }

    public Optional<Account> findById(UUID id) { return accountRepository.findById(id); }

    public List<Account> findAll() { return accountRepository.findAll(); }

    public BigDecimal getBalance(UUID id) {
        return accountRepository.findById(id).map(Account::getBalance).orElse(null);
    }

    @Transactional
    public void debit(UUID accountId, UUID transactionId, BigDecimal amount) {
        // idempotency - check if this transaction was already processed
        if (accountUpdateRepository.findByTransactionId(transactionId).isPresent()) {
            return; // Already processed, safe to return
        }
        
        // Acquire pessimistic write lock and fetch account
        Account account = accountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
        
        // Validate account status
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new IllegalStateException("Account is not active: " + account.getStatus());
        }
        
        // Atomic check-and-debit - prevents TOCTOU race condition
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException(
                String.format("INSUFFICIENT_FUNDS: account=%s, available=%s, requested=%s",
                    accountId, account.getBalance(), amount)
            );
        }
        
        // Update balance
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        // Record the update for audit trail
        AccountUpdate update = AccountUpdate.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .transactionId(transactionId)
                .amount(amount.negate())
                .type("DEBIT")
                .createdAt(Instant.now())
                .build();
        accountUpdateRepository.save(update);
    }

    @Transactional
    public void credit(UUID accountId, UUID transactionId, BigDecimal amount) {
        // idempotency - check if this transaction was already processed
        if (accountUpdateRepository.findByTransactionId(transactionId).isPresent()) {
            return; // Already processed, safe to return
        }
        
        // Acquire pessimistic write lock and fetch account
        Account account = accountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
        
        // Validate account status
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new IllegalStateException("Account is not active: " + account.getStatus());
        }
        
        // Update balance
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        // Record the update for audit trail
        AccountUpdate update = AccountUpdate.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .transactionId(transactionId)
                .amount(amount)
                .type("CREDIT")
                .createdAt(Instant.now())
                .build();
        accountUpdateRepository.save(update);
    }
}
