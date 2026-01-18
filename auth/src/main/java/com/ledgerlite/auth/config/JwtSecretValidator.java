package com.ledgerlite.auth.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Validates JWT secret configuration on application startup.
 * Ensures the JWT secret meets minimum security requirements.
 */
@Component
public class JwtSecretValidator implements InitializingBean {

    private static final int MIN_SECRET_LENGTH = 32; // 256 bits minimum

    @Value("${ledgerlite.jwt.secret}")
    private String jwtSecret;

    @Override
    public void afterPropertiesSet() {
        if (jwtSecret == null || jwtSecret.trim().isEmpty()) {
            throw new IllegalStateException(
                "JWT secret cannot be empty. Set JWT_SECRET environment variable."
            );
        }

        if (jwtSecret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                String.format(
                    "JWT secret must be at least %d characters (256 bits) for security. " +
                    "Current length: %d characters. Set a stronger JWT_SECRET environment variable.",
                    MIN_SECRET_LENGTH, jwtSecret.length()
                )
            );
        }

        // Additional security check: warn if secret looks like a default/test value
        if (jwtSecret.matches("^[a-f0-9]{32,}$")) {
            System.err.println(
                "WARNING: JWT secret appears to be a simple hex string. " +
                "Consider using a stronger, randomly generated secret."
            );
        }
    }
}
