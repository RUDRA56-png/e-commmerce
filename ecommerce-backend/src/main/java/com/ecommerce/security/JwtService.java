package com.ecommerce.security;

import com.ecommerce.config.JwtConfig;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expirationMs;

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    public JwtService(JwtConfig cfg) {
        String secret = cfg.secret();
        if (secret == null || secret.isBlank()) secret = loadOrCreateLocalSecret();
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret.trim()));
        this.expirationMs = cfg.expirationMs();
    }

    /** Local-development convenience: create a random secret once and reuse it across restarts. */
    private static String loadOrCreateLocalSecret() {
        Path file = Path.of("data", "jwt-secret.txt");
        try {
            if (Files.exists(file)) return Files.readString(file).trim();
            byte[] raw = new byte[64];
            new SecureRandom().nextBytes(raw);
            String secret = Base64.getEncoder().encodeToString(raw);
            Files.createDirectories(file.getParent());
            Files.writeString(file, secret);
            log.warn("JWT_SECRET not set - generated a local secret in {}. Set JWT_SECRET in production.", file.toAbsolutePath());
            return secret;
        } catch (IOException e) {
            log.warn("Could not persist JWT secret ({}); using a temporary one - logins reset on restart.", e.getMessage());
            byte[] raw = new byte[64];
            new SecureRandom().nextBytes(raw);
            return Base64.getEncoder().encodeToString(raw);
        }
    }

    public long getExpirationMs() { return expirationMs; }

    public String generate(String email, String jti) {
        Date now = new Date();
        return Jwts.builder().subject(email).id(jti).issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs)).signWith(key).compact();
    }

    /** Throws JwtException if the token is invalid or expired. */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
