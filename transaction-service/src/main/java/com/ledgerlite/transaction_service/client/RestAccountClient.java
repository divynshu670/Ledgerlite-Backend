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
import java.util.Map;
import java.util.UUID;

@Component
public class RestAccountClient implements AccountClient {

    private static final Logger log = LoggerFactory.getLogger(RestAccountClient.class);
    
    private final RestTemplate restTemplate;
    private final String accountServiceBaseUrl;

    public RestAccountClient(RestTemplate restTemplate,
                             @Value("${services.account-url}") String accountServiceBaseUrl) {
        this.restTemplate = restTemplate;
        this.accountServiceBaseUrl = accountServiceBaseUrl;
    }

    @Override
    @CircuitBreaker(name = "accountService", fallbackMethod = "getBalanceFallback")
    @Retry(name = "accountService")
    @TimeLimiter(name = "accountService")
    public BigDecimal getBalance(UUID accountId) {
        String balUrl = accountServiceBaseUrl + "/accounts/" + accountId + "/balance";
        return restTemplate.getForObject(balUrl, BigDecimal.class);
    }
    
    private BigDecimal getBalanceFallback(UUID accountId, Exception ex) {
        log.error("Circuit breaker fallback for getBalance({}): {}", accountId, ex.getMessage());
        throw new RuntimeException("Account service unavailable. Please try again later.", ex);
    }

    @Override
    @CircuitBreaker(name = "accountService", fallbackMethod = "debitFallback")
    @Retry(name = "accountService")
    @TimeLimiter(name = "accountService")
    public void debit(UUID accountId, UUID transactionId, BigDecimal amount) {
        Map<String, Object> debitReq = Map.of(
                "transactionId", transactionId,
                "amount", amount
        );
        restTemplate.postForObject(accountServiceBaseUrl + "/accounts/" + accountId + "/debit", debitReq, Object.class);
    }
    
    private void debitFallback(UUID accountId, UUID transactionId, BigDecimal amount, Exception ex) {
        log.error("Circuit breaker fallback for debit({}, {}, {}): {}", 
            accountId, transactionId, amount, ex.getMessage());
        throw new RuntimeException("Account service unavailable. Debit operation failed.", ex);
    }

    @Override
    @CircuitBreaker(name = "accountService", fallbackMethod = "creditFallback")
    @Retry(name = "accountService")
    @TimeLimiter(name = "accountService")
    public void credit(UUID accountId, UUID transactionId, BigDecimal amount) {
        Map<String, Object> creditReq = Map.of(
                "transactionId", transactionId,
                "amount", amount
        );
        restTemplate.postForObject(accountServiceBaseUrl + "/accounts/" + accountId + "/credit", creditReq, Object.class);
    }
    
    private void creditFallback(UUID accountId, UUID transactionId, BigDecimal amount, Exception ex) {
        log.error("Circuit breaker fallback for credit({}, {}, {}): {}", 
            accountId, transactionId, amount, ex.getMessage());
        throw new RuntimeException("Account service unavailable. Credit operation failed.", ex);
    }
}
