package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.entity.PasswordResetToken;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.PasswordResetTokenRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-30T10:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordResetTokenRepository tokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailService emailService;

    private final User user = new User("student@example.com", "old-hash", Role.APPLICANT);
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(
                userRepository,
                tokenRepository,
                passwordEncoder,
                emailService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                "https://passageai.pages.dev/",
                60);
    }

    @Test
    void unknownEmailSilentlySucceedsWithoutSendingEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        service.requestReset("  Missing@Example.com ");

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendPasswordReset(any(), any(), anyInt());
    }

    @Test
    void requestResetStoresHashedTokenAndEmailsLink() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        service.requestReset("student@example.com");

        ArgumentCaptor<PasswordResetToken> savedCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(savedCaptor.capture());

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordReset(eq("student@example.com"), urlCaptor.capture(), eq(60));

        String url = urlCaptor.getValue();
        assertThat(url).startsWith("https://passageai.pages.dev/reset-password?token=");
        String rawToken = url.substring(url.indexOf("token=") + "token=".length());

        PasswordResetToken saved = savedCaptor.getValue();
        assertThat(saved.getTokenHash()).isEqualTo(PasswordResetService.sha256Hex(rawToken));
        assertThat(saved.getTokenHash()).isNotEqualTo(rawToken);
        assertThat(saved.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(60)));
    }

    @Test
    void repeatedRequestsWithinCooldownAreIgnored() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        service.requestReset("student@example.com");
        service.requestReset("student@example.com");

        verify(emailService).sendPasswordReset(eq("student@example.com"), any(), eq(60));
    }

    @Test
    void validTokenResetsPasswordAndMarksTokenUsed() {
        String rawToken = "valid-raw-token";
        PasswordResetToken token = new PasswordResetToken(
                user,
                PasswordResetService.sha256Hex(rawToken),
                NOW.plus(Duration.ofMinutes(30)),
                NOW.minus(Duration.ofMinutes(30)));
        when(tokenRepository.findByTokenHash(PasswordResetService.sha256Hex(rawToken)))
                .thenReturn(Optional.of(token));
        when(passwordEncoder.encode("NewStrongPass1!")).thenReturn("new-hash");

        service.resetPassword(rawToken, "NewStrongPass1!");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(token.isUsed()).isTrue();
        assertThat(token.getUsedAt()).isEqualTo(NOW);
    }

    @Test
    void expiredOrAlreadyUsedTokensAreRejected() {
        String expiredRaw = "expired-token";
        PasswordResetToken expired = new PasswordResetToken(
                user,
                PasswordResetService.sha256Hex(expiredRaw),
                NOW.minusSeconds(1),
                NOW.minus(Duration.ofHours(2)));
        when(tokenRepository.findByTokenHash(PasswordResetService.sha256Hex(expiredRaw)))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.resetPassword(expiredRaw, "NewStrongPass1!"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("invalid or has expired");

        String usedRaw = "used-token";
        PasswordResetToken used = new PasswordResetToken(
                user,
                PasswordResetService.sha256Hex(usedRaw),
                NOW.plus(Duration.ofMinutes(30)),
                NOW.minus(Duration.ofMinutes(5)));
        used.markUsed(NOW.minusSeconds(10));
        when(tokenRepository.findByTokenHash(PasswordResetService.sha256Hex(usedRaw)))
                .thenReturn(Optional.of(used));

        assertThatThrownBy(() -> service.resetPassword(usedRaw, "NewStrongPass1!"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("invalid or has expired");
    }
}
