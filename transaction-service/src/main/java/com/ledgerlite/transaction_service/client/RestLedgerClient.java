package com.ledgerlite.transaction_service.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class RestLedgerClient implements LedgerClient {

    private static final Logger log = LoggerFactory.getLogger(RestLedgerClient.class);
    
    private final RestTemplate restTemplate;
    private final String ledgerServiceBaseUrl;

    public RestLedgerClient(RestTemplate restTemplate,
                            @Value("${services.ledger-url}") String ledgerServiceBaseUrl) {
        this.restTemplate = restTemplate;
        this.ledgerServiceBaseUrl = ledgerServiceBaseUrl;
    }

    @Override
    @CircuitBreaker(name = "ledgerService", fallbackMethod = "writeTransferEntriesFallback")
    @Retry(name = "ledgerService")
    @TimeLimiter(name = "ledgerService")
    public void writeTransferEntries(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount) {
        Map<String, Object> payload = Map.of(
                "transactionId", transactionId,
                "entries", List.of(
                        Map.of("accountId", fromAccount, "amount", amount, "type", "DEBIT"),
                        Map.of("accountId", toAccount, "amount", amount, "type", "CREDIT")
                )
        );
        restTemplate.postForObject(ledgerServiceBaseUrl + "/ledger/entries", payload, Object.class);
    }
    
    private void writeTransferEntriesFallback(UUID transactionId, UUID fromAccount, UUID toAccount, 
                                              BigDecimal amount, Exception ex) {
        log.error("Circuit breaker fallback for writeTransferEntries({}, {}, {}, {}): {}", 
            transactionId, fromAccount, toAccount, amount, ex.getMessage());
        throw new RuntimeException("Ledger service unavailable. Could not write transfer entries.", ex);
    }

    @Override
    public void writeReversingEntries(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount) {
        Map<String, Object> payload = Map.of(
                "transactionId", transactionId,
                "entries", List.of(
                        Map.of("accountId", fromAccount, "amount", amount, "type", "CREDIT"),
                        Map.of("accountId", toAccount, "amount", amount, "type", "DEBIT")
                )
        );
        restTemplate.postForObject(ledgerServiceBaseUrl + "/ledger/entries", payload, Object.class);
    }
}
