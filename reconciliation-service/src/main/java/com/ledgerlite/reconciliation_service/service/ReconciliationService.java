//service/ReconciliationService.java
package com.ledgerlite.reconciliation_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.ledgerlite.reconciliation_service.dto.AccountDto;
import com.ledgerlite.reconciliation_service.dto.LedgerEntryDto;
import com.ledgerlite.reconciliation_service.entity.ReconciliationReport;
import com.ledgerlite.reconciliation_service.repository.ReconciliationReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReconciliationService {

    private final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final ReconciliationReportRepository repo;
    private final RestTemplate rest;
    private final ObjectMapper mapper;

    private final String accountUrl;
    private final String ledgerUrl;
    private final String notificationUrl;

    public ReconciliationService(ReconciliationReportRepository repo, RestTemplate rest, ObjectMapper mapper,
                                 @Value("${services.account-url}") String accountUrl,
                                 @Value("${services.ledger-url}") String ledgerUrl,
                                 @Value("${services.notification-url}") String notificationUrl) {
        this.repo = repo;
        this.rest = rest;
        this.mapper = mapper;
        this.accountUrl = accountUrl;
        this.ledgerUrl = ledgerUrl;
        this.notificationUrl = notificationUrl;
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
        List<AccountDto> accounts = fetchAccounts();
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
                .runAt(started)
                .accountsChecked(checked)
                .mismatches(issuesList.size())
                .issues(serializeSafe(issuesList))
                .createdAt(Instant.now())
                .build();

        repo.save(report);

        // If mismatches found, optionally notify (best-effort)
        if (!issuesList.isEmpty()) {
            try {
                Map<String,Object> event = Map.of(
                        "type", "RECONCILIATION_ISSUE_FOUND",
                        "payload", Map.of("reportId", report.getId(), "mismatches", issuesList.size(), "runAt", report.getRunAt().toString())
                );
                rest.postForObject(notificationUrl + "/events", event, Object.class);
            } catch (RestClientException ex) {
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
        try {
            String url = accountUrl + "/accounts";
            AccountDto[] arr = rest.getForObject(url, AccountDto[].class);
            if (arr == null) return Collections.emptyList();
            return Arrays.asList(arr);
        } catch (RestClientException ex) {
            log.error("Failed to fetch accounts from {} : {}", accountUrl, ex.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Fetch ledger entries for a specific account by calling Ledger service endpoint.
     */
    protected List<LedgerEntryDto> fetchLedgerEntriesForAccount(UUID accountId) {
        try {
            String url = ledgerUrl + "/ledger/accounts/" + accountId + "/entries";
            LedgerEntryDto[] arr = rest.getForObject(url, LedgerEntryDto[].class);
            if (arr == null) return Collections.emptyList();
            return Arrays.asList(arr);
        } catch (RestClientException ex) {
            log.error("Failed to fetch ledger entries for account {}: {}", accountId, ex.getMessage());
            return Collections.emptyList();
        }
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
