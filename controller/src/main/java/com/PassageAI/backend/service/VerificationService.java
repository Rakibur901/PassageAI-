package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceLabel;
import com.PassageAI.backend.dto.VerificationRequest;
import com.PassageAI.backend.dto.VerificationResponse;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.ReferenceSource;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verification of reference data (F24). Every reference record is listed;
 * the ones nobody checked are PENDING and have no row of their own.
 */
@Service
public class VerificationService {

    private final VerificationRecordRepository verificationRepository;
    private final UserRepository userRepository;
    private final ReferenceCatalog catalog;
    private final Clock clock;
    private final int maxAgeDays;

    public VerificationService(VerificationRecordRepository verificationRepository,
                               UserRepository userRepository,
                               ReferenceCatalog catalog,
                               Clock clock,
                               @Value("${app.verification.max-age-days:180}") int maxAgeDays) {
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.catalog = catalog;
        this.clock = clock;
        this.maxAgeDays = maxAgeDays;
    }

    @Transactional(readOnly = true)
    public PageResponse<VerificationResponse> list(ReferenceDataType type, int page, int size,
                                                   String q) {
        PageResponse<ReferenceLabel> targets = catalog.list(type, page, size, q);
        List<UUID> ids = targets.content().stream().map(ReferenceLabel::id).toList();
        Map<UUID, VerificationRecord> records = verificationRepository
                .findByTargetTypeAndTargetIdIn(type, ids).stream()
                .collect(Collectors.toMap(VerificationRecord::getTargetId, Function.identity()));
        return new PageResponse<>(
                targets.content().stream()
                        .map(target -> VerificationResponse.from(
                                type, target, records.get(target.id())))
                        .toList(),
                targets.page(), targets.size(), targets.totalItems(),
                targets.totalPages(), targets.first(), targets.last());
    }

    /** Marks a record verified or outdated in the admin's name. */
    @Transactional
    public VerificationResponse check(UUID adminId, ReferenceDataType type, UUID targetId,
                                      VerificationRequest request) {
        if (request.status() == VerificationStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Status must be VERIFIED or OUTDATED");
        }
        ReferenceLabel target = catalog.get(type, targetId);
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        VerificationRecord record = recordFor(type, targetId);
        record.check(request.status(), admin, Instant.now(clock), request.notes());
        return VerificationResponse.from(type, target, verificationRepository.save(record));
    }

    /** An approved F23 update was just reviewed, so it counts as a check. */
    @Transactional
    public void recordApproval(ReferenceDataType type, UUID targetId,
                               ReferenceSource source, User admin) {
        VerificationRecord record = recordFor(type, targetId);
        record.assignSource(source);
        record.check(VerificationStatus.VERIFIED, admin, Instant.now(clock), null);
        verificationRepository.save(record);
    }

    /** Marks checks older than the limit outdated, so admins look again. */
    @Scheduled(cron = "${app.verification.expire-cron:0 0 3 * * *}")
    @Transactional
    public int expireOldChecks() {
        Instant oldest = Instant.now(clock).minus(Duration.ofDays(maxAgeDays));
        List<VerificationRecord> expired = verificationRepository
                .findByStatusAndVerifiedAtBefore(VerificationStatus.VERIFIED, oldest);
        expired.forEach(record -> record.expire(
                "Not checked for more than %d days.".formatted(maxAgeDays)));
        return expired.size();
    }

    private VerificationRecord recordFor(ReferenceDataType type, UUID targetId) {
        return verificationRepository.findByTargetTypeAndTargetId(type, targetId)
                .orElseGet(() -> new VerificationRecord(type, targetId));
    }
}
