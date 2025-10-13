//service/AccountService
package com.ledgerlite.account_service.service;

import com.ledgerlite.account_service.entity.Account;
import com.ledgerlite.account_service.entity.AccountUpdate;
import com.ledgerlite.account_service.repository.AccountRepository;
import com.ledgerlite.account_service.repository.AccountUpdateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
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

    public BigDecimal getBalance(UUID id) {
        return accountRepository.findById(id).map(Account::getBalance).orElse(null);
    }

    @Transactional
    public synchronized boolean debit(UUID accountId, UUID transactionId, BigDecimal amount) {
        // idempotency
        if (accountUpdateRepository.findByTransactionId(transactionId).isPresent()) return true;
        Account account = accountRepository.findById(accountId).orElseThrow();
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("INSUFFICIENT_FUNDS");
        }
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        AccountUpdate update = AccountUpdate.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .transactionId(transactionId)
                .amount(amount.negate())
                .type("DEBIT")
                .createdAt(Instant.now())
                .build();
        accountUpdateRepository.save(update);
        return true;
    }

    @Transactional
    public synchronized boolean credit(UUID accountId, UUID transactionId, BigDecimal amount) {
        if (accountUpdateRepository.findByTransactionId(transactionId).isPresent()) return true;
        Account account = accountRepository.findById(accountId).orElseThrow();
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        AccountUpdate update = AccountUpdate.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .transactionId(transactionId)
                .amount(amount)
                .type("CREDIT")
                .createdAt(Instant.now())
                .build();
        accountUpdateRepository.save(update);
        return true;
    }
}
