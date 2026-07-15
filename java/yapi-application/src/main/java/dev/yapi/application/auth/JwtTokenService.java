package dev.yapi.application.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT 签发/校验，使用 jjwt 0.12.x。
 *
 * <p>原 Node 用 {@code jwt.sign(uid, passsalt)} 以 passsalt 作密钥；Java 版改用统一 secret。
 */
@Service
public class JwtTokenService {

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtTokenService(
        @Value("${yapi.jwt.secret:dev-secret-please-change-in-prod-min-32-chars}") String secret,
        @Value("${yapi.jwt.ttl-seconds:604800}") long ttlSeconds
    ) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // jjwt 要求 HS256 密钥至少 32 字节；不足则补齐
            bytes = java.util.Arrays.copyOf(bytes, 32);
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttlSeconds = ttlSeconds;
    }

    public String generate(Map<String, Object> claims, long uid) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
            .claims(claims)
            .subject(String.valueOf(uid))
            .issuedAt(new Date(now))
            .expiration(new Date(now + ttlSeconds * 1000))
            .signWith(key)
            .compact();
    }

    public Jws<Claims> parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
    }

    public long ttlSeconds() {
        return ttlSeconds;
    }
}
