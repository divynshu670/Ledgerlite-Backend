package com.ledgerlite.reconciliation_service.client;

import com.ledgerlite.reconciliation_service.dto.LedgerEntryDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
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
    public List<LedgerEntryDto> fetchLedgerEntriesForAccount(UUID accountId) {
        try {
            String url = ledgerServiceBaseUrl + "/ledger/accounts/" + accountId + "/entries";
            LedgerEntryDto[] arr = restTemplate.getForObject(url, LedgerEntryDto[].class);
            if (arr == null) return Collections.emptyList();
            return Arrays.asList(arr);
        } catch (RestClientException ex) {
            log.error("Failed to fetch ledger entries for account {}: {}", accountId, ex.getMessage());
            return Collections.emptyList();
        }
    }
}
