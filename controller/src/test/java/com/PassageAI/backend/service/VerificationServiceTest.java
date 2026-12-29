package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceLabel;
import com.PassageAI.backend.dto.VerificationRequest;
import com.PassageAI.backend.dto.VerificationResponse;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.ReferenceSource;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.VerificationRecord;
import com.PassageAI.backend.entity.VerificationStatus;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.repository.VerificationRecordRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T08:00:00Z");
    private static final ReferenceDataType TYPE = ReferenceDataType.HOSPITAL;
    private static final UUID ADMIN = UUID.randomUUID();
    private static final UUID TARGET = UUID.randomUUID();

    @Mock
    private VerificationRecordRepository verificationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ReferenceCatalog catalog;

    private final User admin = new User("admin@example.com", "hash", Role.ADMIN);
    private VerificationService service;

    @BeforeEach
    void setUp() {
        service = new VerificationService(verificationRepository, userRepository, catalog,
                Clock.fixed(NOW, ZoneOffset.UTC), 180);
        lenient().when(userRepository.findById(ADMIN)).thenReturn(Optional.of(admin));
        lenient().when(catalog.get(TYPE, TARGET))
                .thenReturn(new ReferenceLabel(TARGET, "St Thomas, London"));
        lenient().when(verificationRepository.save(any()))
                .thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void uncheckedRecordsAreListedAsPending() {
        UUID other = UUID.randomUUID();
        VerificationRecord record = new VerificationRecord(TYPE, TARGET);
        record.check(VerificationStatus.VERIFIED, admin, NOW, "Called them");
        when(catalog.list(TYPE, 0, 20, null)).thenReturn(new PageResponse<>(
                List.of(new ReferenceLabel(TARGET, "A"), new ReferenceLabel(other, "B")),
                0, 20, 2, 1, true, true));
        when(verificationRepository.findByTargetTypeAndTargetIdIn(TYPE, List.of(TARGET, other)))
                .thenReturn(List.of(record));

        PageResponse<VerificationResponse> page = service.list(TYPE, 0, 20, null);

        assertThat(page.content()).extracting(VerificationResponse::status)
                .containsExactly(VerificationStatus.VERIFIED, VerificationStatus.PENDING);
        assertThat(page.content().getFirst().verifiedBy()).isEqualTo("admin@example.com");
        assertThat(page.totalItems()).isEqualTo(2);
    }

    @Test
    void aCheckStoresWhoWhenAndWhy() {
        VerificationResponse response = service.check(ADMIN, TYPE, TARGET,
                new VerificationRequest(VerificationStatus.OUTDATED, " Moved "));

        assertThat(response.status()).isEqualTo(VerificationStatus.OUTDATED);
        assertThat(response.label()).isEqualTo("St Thomas, London");
        assertThat(response.verifiedAt()).isEqualTo(NOW);
        assertThat(response.verifiedBy()).isEqualTo("admin@example.com");
        assertThat(response.notes()).isEqualTo("Moved");
    }

    @Test
    void checkingAgainUpdatesTheSameRow() {
        VerificationRecord record = new VerificationRecord(TYPE, TARGET);
        when(verificationRepository.findByTargetTypeAndTargetId(TYPE, TARGET))
                .thenReturn(Optional.of(record));

        service.check(ADMIN, TYPE, TARGET,
                new VerificationRequest(VerificationStatus.VERIFIED, null));

        verify(verificationRepository).save(record);
        assertThat(record.getStatus()).isEqualTo(VerificationStatus.VERIFIED);
    }

    @Test
    void pendingCannotBeSetAndMissingRecordsAreNotFound() {
        assertThatThrownBy(() -> service.check(ADMIN, TYPE, TARGET,
                new VerificationRequest(VerificationStatus.PENDING, null)))
                .isInstanceOf(ApiException.class);

        UUID missing = UUID.randomUUID();
        when(catalog.get(TYPE, missing))
                .thenThrow(new ResourceNotFoundException("Hospital not found"));
        assertThatThrownBy(() -> service.check(ADMIN, TYPE, missing,
                new VerificationRequest(VerificationStatus.VERIFIED, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(verificationRepository);
    }

    @Test
    void approvingACollectedUpdateVerifiesTheRecordWithItsSource() {
        ReferenceSource source = new ReferenceSource("Feed", "https://example.com/f",
                TYPE, 7, false);
        source.markRetrieved(NOW);

        service.recordApproval(TYPE, TARGET, source, admin);

        ArgumentCaptor<VerificationRecord> saved =
                ArgumentCaptor.forClass(VerificationRecord.class);
        verify(verificationRepository).save(saved.capture());
        VerificationResponse response = VerificationResponse.from(TYPE,
                new ReferenceLabel(TARGET, "A"), saved.getValue());
        assertThat(response.status()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(response.sourceUrl()).isEqualTo("https://example.com/f");
        assertThat(response.sourceLastRetrievedAt()).isEqualTo(NOW);
    }

    @Test
    void oldChecksExpireInTheNameOfTheSystem() {
        VerificationRecord record = new VerificationRecord(TYPE, TARGET);
        Instant checkedAt = NOW.minus(Duration.ofDays(200));
        record.check(VerificationStatus.VERIFIED, admin, checkedAt, null);
        when(verificationRepository.findByStatusAndVerifiedAtBefore(
                VerificationStatus.VERIFIED, NOW.minus(Duration.ofDays(180))))
                .thenReturn(List.of(record));

        assertThat(service.expireOldChecks()).isEqualTo(1);

        assertThat(record.getStatus()).isEqualTo(VerificationStatus.OUTDATED);
        assertThat(record.getVerifiedBy()).isNull();
        assertThat(record.getVerifiedAt()).isEqualTo(checkedAt);
        assertThat(record.getNotes()).contains("180 days");
    }
}
