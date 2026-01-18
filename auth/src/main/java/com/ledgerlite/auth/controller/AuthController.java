//controller/AuthController
package com.ledgerlite.auth.controller;

import com.ledgerlite.auth.config.LedgerliteProperties;
import com.ledgerlite.auth.dto.*;
import com.ledgerlite.auth.entity.OtpEntity;
import com.ledgerlite.auth.entity.UserEntity;
import com.ledgerlite.auth.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Operations related to user authentication and authorization")
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OtpService otpService;
    private final LedgerliteProperties props;

    @PostMapping("/signup")
    @Operation(summary = "User signup", description = "Register a new user account")
    @ApiResponse(responseCode = "201", description = "User registered successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(type = "object", example = "{\"id\": \"uuid-string\", \"email\": \"user@example.com\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid user data")
    public ResponseEntity<?> signup(@Valid @RequestBody SignupRequest request) {
        UserEntity u = userService.signup(request);
        Map<String, Object> resp = Map.of("id", u.getId(), "email", u.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user and return access/refresh tokens")
    @ApiResponse(responseCode = "200", description = "Login successful",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = TokenResponse.class)))
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        UserEntity user = userService.authenticate(request);
        Map<String,Object> claims = Map.of("roles", user.getRoles());
        String accessToken = jwtService.generateAccessToken(user.getId().toString(), claims);
        String rawRefresh = UUID.randomUUID().toString();
        refreshTokenService.createRefreshToken(user.getId(), rawRefresh);
        TokenResponse tr = new TokenResponse(accessToken, props.getJwt().getExpirationMs(), rawRefresh, props.getRefresh().getExpirationMs());
        return ResponseEntity.ok(tr);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Generate a new access token using refresh token")
    @ApiResponse(responseCode = "200", description = "Token refreshed successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(type = "object", example = "{\"accessToken\": \"jwt-token\", \"accessTokenExpiresInMs\": 900000}")))
    @ApiResponse(responseCode = "401", description = "Invalid refresh token")
    public ResponseEntity<?> refresh(@RequestBody Map<String,String> body) {
        String refresh = body.get("refreshToken");
        String userId = body.get("userId");
        if (refresh == null || userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error","refreshToken and userId required"));
        }
        UUID uid = UUID.fromString(userId);
        boolean ok = refreshTokenService.validate(uid, refresh);
        if (!ok) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","invalid refresh token"));
        String accessToken = jwtService.generateAccessToken(userId, Map.of());
        return ResponseEntity.ok(Map.of("accessToken", accessToken, "accessTokenExpiresInMs", props.getJwt().getExpirationMs()));
    }

    @PostMapping("/otp/send")
    @Operation(summary = "Send OTP", description = "Generate and send one-time password for verification")
    @ApiResponse(responseCode = "200", description = "OTP sent successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(type = "object", example = "{\"otpId\": \"uuid-string\", \"expiresAt\": \"2023-12-01T10:00:00Z\"}")))
    public ResponseEntity<?> sendOtp(@RequestBody OtpRequest request) {
        UUID userId = null; // allow null for unauth flows; optionally pass userId
        OtpEntity otp = otpService.createOtp(userId, request.getPurpose());
        return ResponseEntity.ok(Map.of("otpId", otp.getId(), "expiresAt", otp.getExpiresAt()));
    }

    @PostMapping("/otp/verify")
    @Operation(summary = "Verify OTP", description = "Validate one-time password code")
    @ApiResponse(responseCode = "200", description = "OTP verified successfully",
        content = @Content(mediaType = "application/json", 
            schema = @Schema(type = "object", example = "{\"verified\": true}")))
    @ApiResponse(responseCode = "400", description = "Invalid OTP")
    public ResponseEntity<?> verifyOtp(@RequestBody OtpVerifyRequest request) {
        boolean ok = otpService.verifyOtp(request.getOtpId(), request.getCode());
        return ResponseEntity.ok(Map.of("verified", ok));
    }
}
