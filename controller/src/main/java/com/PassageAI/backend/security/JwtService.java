package com.PassageAI.backend.security;

import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes long");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    public record ParsedToken(UserPrincipal principal, Instant issuedAt) {
    }

    /**
     * Verifies the signature and expiry, then maps the claims to the principal.
     *
     * @throws JwtException if the token is invalid or expired
     * @throws IllegalArgumentException if a claim has an unexpected value
     */
    public UserPrincipal parseToken(String token) {
        return parseTokenWithMeta(token).principal();
    }

    /** Verifies the signature and expiry, returning both principal and issued-at time. */
    public ParsedToken parseTokenWithMeta(String token) {
        Claims claims = parse(token).getPayload();
        UUID userId = UUID.fromString(claims.getSubject());

        String email = claims.get("email", String.class);
        String role = claims.get("role", String.class);
        if (role == null) {
            throw new MalformedJwtException("Token is missing the role claim");
        }

        Date issuedAtDate = claims.getIssuedAt();
        Instant issuedAt = issuedAtDate == null ? Instant.EPOCH : issuedAtDate.toInstant();
        return new ParsedToken(new UserPrincipal(userId, email, Role.valueOf(role)), issuedAt);
    }

    private Jws<Claims> parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token);
    }
}
