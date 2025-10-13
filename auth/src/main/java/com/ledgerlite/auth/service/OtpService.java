//service/OtpService
package com.ledgerlite.auth.service;


import com.ledgerlite.auth.entity.OtpEntity;
import com.ledgerlite.auth.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.time.Instant;
import java.util.Random;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class OtpService {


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
// Mock delivery: log to console (in prod send via provider)
        System.out.println("[MOCK OTP DELIVERY] otpId=" + otp.getId() + " purpose=" + purpose + " code=" + code);
        return otp;
    }


    public boolean verifyOtp(UUID otpId, String code) {
        return otpRepository.findById(otpId)
                .filter(o -> !o.isConsumed())
                .filter(o -> o.getExpiresAt().isAfter(Instant.now()))
                .map(o -> {
                    boolean ok = passwordEncoder.matches(code, o.getCodeHash());
                    if (ok) {
                        o.setConsumed(true);
                    } else {
                        o.setAttempts(o.getAttempts() + 1);
                    }
                    otpRepository.save(o);
                    return ok;
                }).orElse(false);
    }


    private String generateNumericCode(int digits) {
        Random rnd = new Random();
        int max = (int) Math.pow(10, digits) - 1;
        int val = rnd.nextInt(max + 1);
        return String.format("%0" + digits + "d", val);
    }
}