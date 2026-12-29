package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.LoginRequest;
import com.PassageAI.backend.dto.RegisterRequest;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.security.JwtService;
import java.time.Clock;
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
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T08:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    private final User user = new User("a@example.com", "hash", Role.APPLICANT);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, passwordEncoder, jwtService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void aLoginRecordsItsTime() {
        when(userRepository.findByEmail("a@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Passw0rd!", "hash")).thenReturn(true);

        service.login(new LoginRequest("a@example.com", "Passw0rd!"));

        assertThat(user.getLastLoginAt()).isEqualTo(NOW);
    }

    @Test
    void aFailedLoginDoesNot() {
        when(userRepository.findByEmail("a@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("a@example.com", "wrong")))
                .isInstanceOf(ApiException.class);
        assertThat(user.getLastLoginAt()).isNull();
    }

    @Test
    void registeringCountsAsTheFirstLogin() {
        when(passwordEncoder.encode(any())).thenReturn("hash");

        service.register(new RegisterRequest("new@example.com", "Passw0rd!"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getLastLoginAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getRole()).isEqualTo(Role.APPLICANT);
    }
}
