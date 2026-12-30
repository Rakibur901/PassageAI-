package com.PassageAI.backend.service;

import com.PassageAI.backend.entity.PasswordResetToken;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.PasswordResetTokenRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles forgot-password and password-reset flows using cryptographically
 * random, SHA-256-hashed, single-use tokens with anti-enumeration behavior.
 */
@Service
public class PasswordResetService {

    private static final int TOKEN_BYTES = 32;
    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;
    private static final Duration REQUEST_COOLDOWN = Duration.ofSeconds(60);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final Clock clock;
    private final String frontendBaseUrl;
    private final int expiryMinutes;
    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentHashMap<String, Instant> lastRequestByEmail = new ConcurrentHashMap<>();

    @Autowired
    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            Clock clock,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl,
            @Value("${app.password-reset.expiry-minutes:60}") int expiryMinutes) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.clock = clock;
        this.frontendBaseUrl = frontendBaseUrl == null || frontendBaseUrl.isBlank()
                ? "http://localhost:5173"
                : frontendBaseUrl.trim().replaceAll("/+$", "");
        this.expiryMinutes = Math.max(5, expiryMinutes);
    }

    /**
     * Generates a reset token and emails a reset link if the account exists.
     * Always completes silently for unknown emails so callers cannot probe accounts.
     */
    @Transactional
    public void requestReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        Instant now = Instant.now(clock);

        Instant previous = lastRequestByEmail.get(email);
        if (previous != null && now.isBefore(previous.plus(REQUEST_COOLDOWN))) {
            return;
        }
        if (lastRequestByEmail.size() > 10_000) {
            Instant cutoff = now.minus(REQUEST_COOLDOWN);
            lastRequestByEmail.entrySet().removeIf(entry -> entry.getValue().isBefore(cutoff));
        }
        lastRequestByEmail.put(email, now);

        Optional<User> maybeUser = userRepository.findByEmail(email);
        if (maybeUser.isEmpty()) {
            return;
        }

        User user = maybeUser.get();
        tokenRepository.deleteByUserIdAndUsedAtIsNull(user.getId());

        String rawToken = generateRawToken();
        String tokenHash = sha256Hex(rawToken);
        Instant expiresAt = now.plus(Duration.ofMinutes(expiryMinutes));

        tokenRepository.save(new PasswordResetToken(user, tokenHash, expiresAt, now));

        String resetUrl = frontendBaseUrl + "/reset-password?token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        emailService.sendPasswordReset(user.getEmail(), resetUrl, expiryMinutes);
    }

    /** Validates the token and replaces the user's password hash. */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at most 72 bytes");
        }

        String tokenHash = sha256Hex(rawToken);
        PasswordResetToken resetToken = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "This reset link is invalid or has expired."));

        Instant now = Instant.now(clock);
        if (resetToken.isUsed() || resetToken.isExpired(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This reset link is invalid or has expired.");
        }

        User user = resetToken.getUser();
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        resetToken.markUsed(now);
    }

    static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
