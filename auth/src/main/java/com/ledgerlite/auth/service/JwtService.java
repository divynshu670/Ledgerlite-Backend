//service/JwtService
package com.ledgerlite.auth.service;

import com.ledgerlite.auth.config.LedgerliteProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final LedgerliteProperties props;
    private Key key;

    public JwtService(LedgerliteProperties props) {
        this.props = props;
    }

    @PostConstruct
    public void init() {
        String jwtSecret = props.getJwt().getSecret();
        if (jwtSecret == null || jwtSecret.length() < 32) {
            // Warning: in prod use at least 256-bit secret (32+ chars), or use RSA keys.
            System.err.println("WARN: using short/default JWT secret (set env JWT_SECRET)");
        }
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(String subject, Map<String, Object> claims) {
        long now = System.currentTimeMillis();
        long jwtExpMs = props.getJwt().getExpirationMs();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + jwtExpMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims validateTokenAndGetClaims(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null;
        }
    }
}
