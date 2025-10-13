//dto/TokenResponse
package com.ledgerlite.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {
    private String accessToken;
    private long accessTokenExpiresInMs;
    private String refreshToken;
    private long refreshTokenExpiresInMs;
}
