//controller/AuthController
package com.ledgerlite.auth.controller;

import com.ledgerlite.auth.config.LedgerliteProperties;
import com.ledgerlite.auth.dto.*;
import com.ledgerlite.auth.entity.OtpEntity;
import com.ledgerlite.auth.entity.UserEntity;
import com.ledgerlite.auth.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OtpService otpService;
    private final LedgerliteProperties props;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        UserEntity u = userService.signup(request);
        Map<String, Object> resp = Map.of("id", u.getId(), "email", u.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest request) {
        UserEntity user = userService.authenticate(request);
        Map<String,Object> claims = Map.of("roles", user.getRoles());
        String accessToken = jwtService.generateAccessToken(user.getId().toString(), claims);
        String rawRefresh = UUID.randomUUID().toString();
        refreshTokenService.createRefreshToken(user.getId(), rawRefresh);
        TokenResponse tr = new TokenResponse(accessToken, props.getJwt().getExpirationMs(), rawRefresh, props.getRefresh().getExpirationMs());
        return ResponseEntity.ok(tr);
    }

    @PostMapping("/refresh")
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
    public ResponseEntity<?> sendOtp(@RequestBody OtpRequest request) {
        UUID userId = null; // allow null for unauth flows; optionally pass userId
        OtpEntity otp = otpService.createOtp(userId, request.getPurpose());
        return ResponseEntity.ok(Map.of("otpId", otp.getId(), "expiresAt", otp.getExpiresAt()));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<?> verifyOtp(@RequestBody OtpVerifyRequest request) {
        boolean ok = otpService.verifyOtp(request.getOtpId(), request.getCode());
        return ResponseEntity.ok(Map.of("verified", ok));
    }
}
