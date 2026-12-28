package com.PassageAI.backend.service;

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
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Platform usage for admins (F22). Counts only, never anything about one person. */
@Service
public class UsageStatsService {

    static final int ACTIVE_WINDOW_DAYS = 30;

    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final DocumentRepository documentRepository;
    private final VerificationRecordRepository verificationRepository;
    private final AdminReferenceService adminReferenceService;
    private final Clock clock;

    public UsageStatsService(UserRepository userRepository,
                             ApplicationRepository applicationRepository,
                             DocumentRepository documentRepository,
                             VerificationRecordRepository verificationRepository,
                             AdminReferenceService adminReferenceService,
                             Clock clock) {
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.verificationRepository = verificationRepository;
        this.adminReferenceService = adminReferenceService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UsageStatsResponse buildStats() {
        Map<ApplicationStatus, Long> applications = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            applications.put(status, 0L);
        }
        applicationRepository.countByStatus()
                .forEach(row -> applications.put(row.getStatus(), row.getTotal()));

        return new UsageStatsResponse(
                userRepository.count(),
                userRepository.countByLastLoginAtGreaterThanEqual(
                        Instant.now(clock).minus(Duration.ofDays(ACTIVE_WINDOW_DAYS))),
                ACTIVE_WINDOW_DAYS,
                applications.values().stream().mapToLong(Long::longValue).sum(),
                applications,
                documentRepository.count(),
                verification());
    }

    /** Records nobody checked have no row (F24), so PENDING is what is left over. */
    private Map<VerificationStatus, Long> verification() {
        Map<VerificationStatus, Long> counts = new EnumMap<>(VerificationStatus.class);
        for (VerificationStatus status : VerificationStatus.values()) {
            counts.put(status, 0L);
        }
        verificationRepository.countByStatus()
                .forEach(row -> counts.put(row.getStatus(), row.getTotal()));

        AdminStatsResponse reference = adminReferenceService.stats();
        long total = reference.universities() + reference.scholarships()
                + reference.occupations() + reference.hospitals()
                + reference.visaRequirements();
        long checked = counts.get(VerificationStatus.VERIFIED)
                + counts.get(VerificationStatus.OUTDATED);
        counts.put(VerificationStatus.PENDING, Math.max(0, total - checked));
        return counts;
    }
}
