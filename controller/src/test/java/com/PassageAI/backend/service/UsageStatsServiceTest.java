package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.AdminStatsResponse;
import com.PassageAI.backend.dto.UsageStatsResponse;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.VerificationStatus;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.repository.VerificationRecordRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsageStatsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T08:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private VerificationRecordRepository verificationRepository;
    @Mock
    private AdminReferenceService adminReferenceService;

    @Test
    void countsEveryStatusAndTreatsUncheckedRecordsAsPending() {
        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByLastLoginAtGreaterThanEqual(NOW.minus(Duration.ofDays(30))))
                .thenReturn(5L);
        when(documentRepository.count()).thenReturn(9L);
        when(applicationRepository.countByStatus()).thenReturn(List.of(
                applications(ApplicationStatus.IN_PROGRESS, 4),
                applications(ApplicationStatus.DRAFT, 3)));
        when(verificationRepository.countByStatus()).thenReturn(List.of(
                verifications(VerificationStatus.VERIFIED, 6),
                verifications(VerificationStatus.OUTDATED, 1)));
        // Programs (50) and departments (60) are not verified, so they do not count.
        when(adminReferenceService.stats())
                .thenReturn(new AdminStatsResponse(10, 50, 5, 5, 3, 60, 2));

        UsageStatsResponse stats = new UsageStatsService(userRepository,
                applicationRepository, documentRepository, verificationRepository,
                adminReferenceService, Clock.fixed(NOW, ZoneOffset.UTC)).buildStats();

        assertThat(stats.totalUsers()).isEqualTo(12);
        assertThat(stats.activeUsers()).isEqualTo(5);
        assertThat(stats.documentsUploaded()).isEqualTo(9);
        assertThat(stats.totalApplications()).isEqualTo(7);
        assertThat(stats.applicationsByStatus()).containsOnlyKeys(ApplicationStatus.values())
                .containsEntry(ApplicationStatus.DRAFT, 3L)
                .containsEntry(ApplicationStatus.IN_PROGRESS, 4L)
                .containsEntry(ApplicationStatus.REJECTED, 0L);
        assertThat(stats.referenceRecordsByVerification())
                .containsEntry(VerificationStatus.PENDING, 18L)
                .containsEntry(VerificationStatus.VERIFIED, 6L)
                .containsEntry(VerificationStatus.OUTDATED, 1L);
    }

    private static ApplicationRepository.StatusCount applications(
            ApplicationStatus status, long total) {
        return new ApplicationRepository.StatusCount() {
            @Override
            public ApplicationStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

    private static VerificationRecordRepository.StatusCount verifications(
            VerificationStatus status, long total) {
        return new VerificationRecordRepository.StatusCount() {
            @Override
            public VerificationStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
