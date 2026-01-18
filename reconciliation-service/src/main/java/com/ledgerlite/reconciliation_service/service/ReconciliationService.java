//service/ReconciliationService.java
package com.ledgerlite.reconciliation_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.ledgerlite.reconciliation_service.client.AccountClient;
import com.ledgerlite.reconciliation_service.client.LedgerClient;
import com.ledgerlite.reconciliation_service.client.NotificationClient;
import com.ledgerlite.reconciliation_service.dto.AccountDto;
import com.ledgerlite.reconciliation_service.dto.LedgerEntryDto;
import com.ledgerlite.reconciliation_service.entity.ReconciliationReport;
import com.ledgerlite.reconciliation_service.repository.ReconciliationReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class ReconciliationService {

    private final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final ReconciliationReportRepository repo;
    private final ObjectMapper mapper;
    private final AccountClient accountClient;
    private final LedgerClient ledgerClient;
    private final NotificationClient notificationClient;

    public ReconciliationService(ReconciliationReportRepository repo,
                                 ObjectMapper mapper,
                                 AccountClient accountClient,
                                 LedgerClient ledgerClient,
                                 NotificationClient notificationClient) {
        this.repo = repo;
        this.mapper = mapper;
        this.accountClient = accountClient;
        this.ledgerClient = ledgerClient;
        this.notificationClient = notificationClient;
    }

    /**
     * Scheduled run. Cron expression from config.
     */
    @Scheduled(cron = "${reconciliation.cron}")
    public void scheduledRun() {
        log.info("Starting scheduled reconciliation run at {}", Instant.now());
        try {
            runReconciliationAndSave();
        } catch (Exception ex) {
            log.error("Scheduled reconciliation run failed: {}", ex.getMessage(), ex);
        }
    }

    /**
     * Public method to trigger reconciliation synchronously.
     */
    public ReconciliationReport runReconciliationAndSave() {
        Instant started = Instant.now();
        List<Map<String, Object>> issuesList = new ArrayList<>();
        List<AccountDto> accounts = accountClient.fetchAccounts();
        int checked = 0;

        for (AccountDto acct : accounts) {
            checked++;
            BigDecimal accountBalance = acct.getBalance() == null ? BigDecimal.ZERO : acct.getBalance();

            // fetch ledger entries for this account and compute net
            List<LedgerEntryDto> entries = fetchLedgerEntriesForAccount(acct.getId());
            BigDecimal ledgerNet = entries.stream().map(e -> {
                if ("DEBIT".equalsIgnoreCase(e.getType())) return e.getAmount().negate();
                return e.getAmount();
            }).reduce(BigDecimal.ZERO, BigDecimal::add);

            if (ledgerNet.compareTo(accountBalance) != 0) {
                Map<String,Object> issue = new HashMap<>();
                issue.put("accountId", acct.getId());
                issue.put("ownerName", acct.getOwnerName());
                issue.put("accountBalance", accountBalance);
                issue.put("ledgerNet", ledgerNet);
                issue.put("diff", accountBalance.subtract(ledgerNet));
                issuesList.add(issue);
                log.warn("Reconciliation mismatch for account {} diff={}", acct.getId(), accountBalance.subtract(ledgerNet));
            }
        }

        ReconciliationReport report = ReconciliationReport.builder()
                .id(UUID.randomUUID())
                .runName("Scheduled Reconciliation")
                .runAt(started)
                .finishedAt(Instant.now())
                .status(issuesList.isEmpty() ? "SUCCESS" : "PARTIAL")
                .issues(serializeSafe(issuesList))
                .build();
        
        // Set transient fields for backward compatibility
        report.setAccountsChecked(checked);
        report.setMismatches(issuesList.size());

        repo.save(report);

        // If mismatches found, optionally notify (best-effort)
        if (!issuesList.isEmpty()) {
            try {
                notificationClient.sendReconciliationIssueFound(report.getId(), issuesList.size(), report.getRunAt());
            } catch (Exception ex) {
                log.warn("Failed to send reconciliation event: {}", ex.getMessage());
            }
        }

        log.info("Reconciliation run complete: checked={}, mismatches={}", checked, issuesList.size());
        return report;
    }

    /**
     * Fetch accounts list from Account service.
     * NOTE: Account service must expose GET /accounts returning list of accounts.
     */
    protected List<AccountDto> fetchAccounts() {
        return accountClient.fetchAccounts();
    }

    /**
     * Fetch ledger entries for a specific account by calling Ledger service endpoint.
     */
    protected List<LedgerEntryDto> fetchLedgerEntriesForAccount(UUID accountId) {
        return ledgerClient.fetchLedgerEntriesForAccount(accountId);
    }

    private String serializeSafe(Object o) {
        try {
            return mapper.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"serialization_failed\"}";
        }
    }

    public List<ReconciliationReport> getReports() {
        return repo.findAllByOrderByRunAtDesc();
    }

    public Optional<ReconciliationReport> getReportById(UUID id) {
        return repo.findById(id);
    }
}
