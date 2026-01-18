package com.ledgerlite.reconciliation_service.client;

import com.ledgerlite.reconciliation_service.dto.AccountDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
    public List<AccountDto> fetchAccounts() {
        try {
            String url = accountServiceBaseUrl + "/accounts";
            AccountDto[] arr = restTemplate.getForObject(url, AccountDto[].class);
            if (arr == null) return Collections.emptyList();
            return Arrays.asList(arr);
        } catch (RestClientException ex) {
            log.error("Failed to fetch accounts from {} : {}", accountServiceBaseUrl, ex.getMessage());
            return Collections.emptyList();
        }
    }
}
