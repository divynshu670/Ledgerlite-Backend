//service/OtpService
package com.ledgerlite.auth.service;


import com.ledgerlite.auth.entity.OtpEntity;
import com.ledgerlite.auth.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.time.Instant;
import java.util.Random;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final int MAX_OTP_ATTEMPTS = 3;

    private final OtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;


    @Value("${ledgerlite.otp.ttl-seconds}")
    private long otpTtlSeconds;


    public OtpEntity createOtp(UUID userId, String purpose) {
        String code = generateNumericCode(6);
        OtpEntity otp = OtpEntity.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .purpose(purpose)
                .codeHash(passwordEncoder.encode(code))
                .expiresAt(Instant.now().plusSeconds(otpTtlSeconds))
                .attempts(0)
                .consumed(false)
                .build();
        otpRepository.save(otp);
        
        // SECURITY: Never log the actual OTP code in production!
        // For development/testing, OTP should be sent via proper channel (email/SMS)
        log.info("OTP created: id={}, userId={}, purpose={}, expiresAt={}", 
            otp.getId(), userId, purpose, otp.getExpiresAt());
        
        // TODO: In production, send OTP via email/SMS provider
        // For now, mock delivery (only in dev/test environments)
        if ("development".equals(System.getProperty("spring.profiles.active", "development"))) {
            System.out.println("[MOCK OTP DELIVERY] OTP Code: " + code + " (otpId: " + otp.getId() + ")");
        }
        
        return otp;
    }


    /**
     * Verifies an OTP code with brute-force protection.
     * 
     * @param otpId The OTP identifier
     * @param code The code to verify
     * @return true if valid, false otherwise
     * @throws IllegalStateException if OTP is consumed, expired, or max attempts exceeded
     */
    public boolean verifyOtp(UUID otpId, String code) {
        OtpEntity otp = otpRepository.findById(otpId)
                .orElseThrow(() -> new IllegalArgumentException("OTP not found: " + otpId));

        // Check if already consumed
        if (otp.isConsumed()) {
            throw new IllegalStateException("OTP has already been used");
        }

        // Check if expired
        if (otp.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalStateException("OTP has expired");
        }

        // Check if max attempts exceeded (brute-force protection)
        if (otp.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new IllegalStateException(
                String.format("Maximum verification attempts (%d) exceeded for OTP: %s", 
                    MAX_OTP_ATTEMPTS, otpId)
            );
        }

        // Verify the code
        boolean valid = passwordEncoder.matches(code, otp.getCodeHash());

        if (valid) {
            otp.setConsumed(true);
        } else {
            otp.setAttempts(otp.getAttempts() + 1);
        }

        otpRepository.save(otp);
        return valid;
    }


    private String generateNumericCode(int digits) {
        Random rnd = new Random();
        int max = (int) Math.pow(10, digits) - 1;
        int val = rnd.nextInt(max + 1);
        return String.format("%0" + digits + "d", val);
    }
}