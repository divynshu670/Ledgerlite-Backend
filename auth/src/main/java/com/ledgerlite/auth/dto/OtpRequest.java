//dto/OtpRequest
package com.ledgerlite.auth.dto;

import lombok.Data;
@Data
public class OtpRequest {
    private String purpose;
    private String channel;
    private String email;
}
