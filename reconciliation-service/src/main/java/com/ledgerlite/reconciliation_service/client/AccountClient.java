package com.ledgerlite.reconciliation_service.client;

import com.ledgerlite.reconciliation_service.dto.AccountDto;

import java.util.List;

public interface AccountClient {

    List<AccountDto> fetchAccounts();
}
