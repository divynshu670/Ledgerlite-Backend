package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;
import java.util.UUID;

/**
 * Authentication and authorization exceptions
 */
public class InvalidCredentialsException extends BusinessException {
    public InvalidCredentialsException() {
        super("INVALID_CREDENTIALS",
              "Invalid credentials provided",
              HttpStatus.UNAUTHORIZED);
    }
    
    public InvalidCredentialsException(String details) {
        super("INVALID_CREDENTIALS",
              "Invalid credentials: " + details,
              HttpStatus.UNAUTHORIZED);
    }
}

class OtpNotFoundException extends BusinessException {
    public OtpNotFoundException(UUID otpId) {
        super("OTP_NOT_FOUND",
              "OTP not found: " + otpId,
              HttpStatus.NOT_FOUND);
        withDetail("otpId", otpId);
    }
}

class OtpExpiredException extends BusinessException {
    public OtpExpiredException(UUID otpId) {
        super("OTP_EXPIRED",
              "OTP has expired: " + otpId,
              HttpStatus.BAD_REQUEST);
        withDetail("otpId", otpId);
    }
}

class OtpAlreadyConsumedException extends BusinessException {
    public OtpAlreadyConsumedException(UUID otpId) {
        super("OTP_ALREADY_CONSUMED",
              "OTP has already been used: " + otpId,
              HttpStatus.BAD_REQUEST);
        withDetail("otpId", otpId);
    }
}

class OtpAttemptsExceededException extends BusinessException {
    public OtpAttemptsExceededException(UUID otpId, int maxAttempts) {
        super("OTP_ATTEMPTS_EXCEEDED",
              String.format("Maximum verification attempts (%d) exceeded for OTP: %s",
                  maxAttempts, otpId),
              HttpStatus.TOO_MANY_REQUESTS);
        withDetail("otpId", otpId);
        withDetail("maxAttempts", maxAttempts);
    }
}

class UserNotFoundException extends BusinessException {
    public UserNotFoundException(UUID userId) {
        super("USER_NOT_FOUND",
              "User not found: " + userId,
              HttpStatus.NOT_FOUND);
        withDetail("userId", userId);
    }
    
    public UserNotFoundException(String email) {
        super("USER_NOT_FOUND",
              "User not found with email: " + email,
              HttpStatus.NOT_FOUND);
        withDetail("email", email);
    }
}

class UserAlreadyExistsException extends BusinessException {
    public UserAlreadyExistsException(String email) {
        super("USER_ALREADY_EXISTS",
              "User already exists with email: " + email,
              HttpStatus.CONFLICT);
        withDetail("email", email);
    }
}

class RefreshTokenInvalidException extends BusinessException {
    public RefreshTokenInvalidException() {
        super("REFRESH_TOKEN_INVALID",
              "Refresh token is invalid or expired",
              HttpStatus.UNAUTHORIZED);
    }
}
