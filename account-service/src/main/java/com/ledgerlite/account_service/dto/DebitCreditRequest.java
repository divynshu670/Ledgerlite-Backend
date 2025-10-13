// dto/DebitCreditRequest
package com.ledgerlite.account_service.dto;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
public class DebitCreditRequest {
    private UUID transactionId;
    private BigDecimal amount;
}
