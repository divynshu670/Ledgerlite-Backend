//dto/OtpVarificationRequest
package com.ledgerlite.auth.dto;
import lombok.Data;
import java.util.UUID;


@Data
public class OtpVerifyRequest {
    private UUID otpId;
    private String code;
}