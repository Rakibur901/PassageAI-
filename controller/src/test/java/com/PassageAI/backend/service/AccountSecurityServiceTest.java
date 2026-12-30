package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.AuthResponse;
import com.PassageAI.backend.dto.ChangePasswordRequest;
import com.PassageAI.backend.dto.DeleteAccountRequest;
import com.PassageAI.backend.dto.UserDataExportResponse;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.security.JwtService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AccountSecurityServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-30T15:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicantProfileRepository profileRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private DocumentStorage documentStorage;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    private final UUID userId = UUID.randomUUID();
    private final User applicant = new User("student@example.com", "old-hash", Role.APPLICANT);
    private AccountSecurityService service;

    @BeforeEach
    void setUp() {
        service = new AccountSecurityService(
                userRepository,
                profileRepository,
                documentRepository,
                applicationRepository,
                documentStorage,
                passwordEncoder,
                jwtService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void changePasswordUpdatesHashRecordsTimestampAndReturnsFreshToken() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(applicant));
        when(passwordEncoder.matches("OldPass1!", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("NewPass2!", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("NewPass2!")).thenReturn("new-hash");
        when(jwtService.generateToken(applicant)).thenReturn("fresh-jwt");

        AuthResponse response = service.changePassword(
                userId, new ChangePasswordRequest("OldPass1!", "NewPass2!"));

        assertThat(applicant.getPasswordHash()).isEqualTo("new-hash");
        assertThat(applicant.getPasswordChangedAt()).isEqualTo(NOW);
        assertThat(response.token()).isEqualTo("fresh-jwt");
        verify(userRepository).save(applicant);
    }

    @Test
    void changePasswordRejectsWeakPassword() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(applicant));
        when(passwordEncoder.matches("OldPass1!", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(
                userId, new ChangePasswordRequest("OldPass1!", "onlyletters")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("letter and one number");
    }

    @Test
    void exportUserDataReturnsAccountDocumentsAndEmptyApplicationsWhenNoProfile() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(applicant));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        Document doc = new Document(applicant, DocumentType.PASSPORT, "passport.pdf",
                "application/pdf", 1024L, "secret-key.pdf", null);
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(doc));

        UserDataExportResponse export = service.exportUserData(userId);

        assertThat(export.exportedAt()).isEqualTo(NOW);
        assertThat(export.account().email()).isEqualTo("student@example.com");
        assertThat(export.documents()).hasSize(1);
        assertThat(export.documents().getFirst().fileName()).isEqualTo("passport.pdf");
        assertThat(export.applications()).isEmpty();
    }

    @Test
    void deleteAccountPurgesStoredDocumentsBeforeRemovingUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(applicant));
        when(passwordEncoder.matches("OldPass1!", "old-hash")).thenReturn(true);
        Document doc = new Document(applicant, DocumentType.TRANSCRIPT, "transcript.pdf",
                "application/pdf", 2048L, "stored-file-1.pdf", null);
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(doc));

        service.deleteAccount(userId, new DeleteAccountRequest("OldPass1!"));

        verify(documentStorage).delete("stored-file-1.pdf");
        verify(userRepository).delete(applicant);
    }

    @Test
    void adminCannotSelfDelete() {
        User admin = new User("admin@example.com", "admin-hash", Role.ADMIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("AdminPass1!", "admin-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.deleteAccount(
                userId, new DeleteAccountRequest("AdminPass1!")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Administrator accounts");
        verify(userRepository, never()).delete(any());
    }
}
