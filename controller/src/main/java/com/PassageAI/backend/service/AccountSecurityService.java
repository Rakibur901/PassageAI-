package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ApplicantProfileResponse;
import com.PassageAI.backend.dto.ApplicationSummaryResponse;
import com.PassageAI.backend.dto.AuthResponse;
import com.PassageAI.backend.dto.ChangePasswordRequest;
import com.PassageAI.backend.dto.DeleteAccountRequest;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.UserDataExportResponse;
import com.PassageAI.backend.dto.UserResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Self-service account security and data privacy controls:
 * <ul>
 *   <li>Password change with immediate revocation of all prior sessions</li>
 *   <li>Full portable JSON data export (GDPR Art. 20)</li>
 *   <li>Permanent account &amp; uploaded-file erasure (GDPR Art. 17)</li>
 * </ul>
 */
@Service
public class AccountSecurityService {

    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final ApplicantProfileRepository profileRepository;
    private final DocumentRepository documentRepository;
    private final ApplicationRepository applicationRepository;
    private final DocumentStorage documentStorage;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AccountSecurityService(
            UserRepository userRepository,
            ApplicantProfileRepository profileRepository,
            DocumentRepository documentRepository,
            ApplicationRepository applicationRepository,
            DocumentStorage documentStorage,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.documentRepository = documentRepository;
        this.applicationRepository = applicationRepository;
        this.documentStorage = documentStorage;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    /**
     * Verifies current password, updates the hash, records {@code passwordChangedAt}
     * to revoke all prior JWTs, and returns a fresh token for the active device.
     */
    @Transactional
    public AuthResponse changePassword(UUID userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        verifyCurrentPassword(user, request.currentPassword());

        String next = request.newPassword();
        validateNewPassword(next);
        if (passwordEncoder.matches(next, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "New password must be different from your current password");
        }

        Instant now = Instant.now(clock);
        user.updatePasswordHash(passwordEncoder.encode(next), now);
        userRepository.save(user);

        return AuthResponse.bearer(jwtService.generateToken(user), user);
    }

    /** Builds a clean, portable JSON export of the signed-in user's records. */
    @Transactional(readOnly = true)
    public UserDataExportResponse exportUserData(UUID userId) {
        User user = requireUser(userId);
        Optional<ApplicantProfile> maybeProfile = profileRepository.findByUserId(userId);

        ApplicantProfileResponse profile = maybeProfile
                .map(ApplicantProfileResponse::from)
                .orElse(null);

        List<DocumentResponse> documents = documentRepository
                .findByOwnerIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(DocumentResponse::from)
                .toList();

        List<ApplicationSummaryResponse> applications = maybeProfile
                .map(p -> applicationRepository.findByProfileId(p.getId(), PageRequest.of(0, 200))
                        .getContent()
                        .stream()
                        .map(ApplicationSummaryResponse::from)
                        .toList())
                .orElse(List.of());

        return new UserDataExportResponse(
                Instant.now(clock),
                UserResponse.from(user),
                profile,
                documents,
                applications);
    }

    /**
     * Permanently deletes the user's stored files (local or Supabase Storage)
     * and removes the account row, cascading all dependent database records.
     */
    @Transactional
    public void deleteAccount(UUID userId, DeleteAccountRequest request) {
        User user = requireUser(userId);
        verifyCurrentPassword(user, request.currentPassword());

        if (user.getRole() == Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Administrator accounts cannot be self-deleted");
        }

        List<Document> documents = documentRepository.findByOwnerIdOrderByCreatedAtDesc(userId);
        for (Document document : documents) {
            if (!document.isLocalOnly()) {
                documentStorage.delete(document.getStoragePath());
            }
        }

        userRepository.delete(user);
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void verifyCurrentPassword(User user, String rawPassword) {
        boolean matches;
        try {
            matches = passwordEncoder.matches(rawPassword, user.getPasswordHash());
        } catch (IllegalArgumentException exception) {
            matches = false;
        }
        if (!matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Current password is incorrect");
        }
    }

    static void validateNewPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Password must be at least 8 characters long");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Password must be at most 72 bytes");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Password must include at least one letter and one number");
        }
    }
}
