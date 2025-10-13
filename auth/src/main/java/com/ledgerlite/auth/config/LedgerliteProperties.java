//config/LedgerLiteProperties
package com.ledgerlite.auth.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ledgerlite")
public class LedgerliteProperties {

    private Jwt jwt = new Jwt();
    private Refresh refresh = new Refresh();
    private Otp otp = new Otp();

    public Jwt getJwt() { return jwt; }
    public Refresh getRefresh() { return refresh; }
    public Otp getOtp() { return otp; }

    public static class Jwt {
        private String secret;
        private long expirationMs;
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
    }

    public static class Refresh {
        private long expirationMs;
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
    }

    public static class Otp {
        private long ttlSeconds;
        public long getTtlSeconds() { return ttlSeconds; }
        public void setTtlSeconds(long ttlSeconds) { this.ttlSeconds = ttlSeconds; }
    }
}
