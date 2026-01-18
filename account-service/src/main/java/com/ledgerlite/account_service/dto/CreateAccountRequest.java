// dto/CreateAccountRequest
package com.ledgerlite.account_service.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class CreateAccountRequest {
    
    @NotBlank(message = "Owner name is required")
    @Size(min = 2, max = 100, message = "Owner name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z\\s'-]+$", 
             message = "Owner name can only contain letters, spaces, hyphens, and apostrophes")
    private String ownerName;
    
    @NotNull(message = "Initial balance is required")
    @DecimalMin(value = "0.00", message = "Initial balance cannot be negative")
    @DecimalMax(value = "1000000000.00", message = "Initial balance too large (max: 1,000,000,000)")
    @Digits(integer = 12, fraction = 2, message = "Invalid balance format (max 12 digits, 2 decimals)")
    private BigDecimal initialBalance;
    
    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "^(USD|EUR|GBP|INR|JPY|CNY|AUD|CAD|CHF|SGD)$", 
             message = "Invalid currency code. Supported: USD, EUR, GBP, INR, JPY, CNY, AUD, CAD, CHF, SGD")
    private String currency;
}

