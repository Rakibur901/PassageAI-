package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.CollectedUpdateResponse;
import com.PassageAI.backend.dto.CollectionResultResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceSourceRequest;
import com.PassageAI.backend.dto.ReferenceSourceResponse;
import com.PassageAI.backend.entity.CollectedUpdate;
import com.PassageAI.backend.entity.CollectedUpdateStatus;
import com.PassageAI.backend.entity.ReferenceSource;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.CollectedUpdateRepository;
import com.PassageAI.backend.repository.ReferenceSourceRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.service.ReferenceCatalog.CollectedRecord;
import com.PassageAI.backend.service.ReferenceCatalog.Proposal;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Automated information collection (F23). Sources are JSON feeds; everything new
 * or different waits for an admin, and live reference data only changes when an
 * update is approved.
 */
@Service
public class DataCollectionService {

    static final int MAX_RECORDS = 200;

    private static final Logger log = LoggerFactory.getLogger(DataCollectionService.class);

    private final ReferenceSourceRepository sourceRepository;
    private final CollectedUpdateRepository updateRepository;
    private final UserRepository userRepository;
    private final SourceFetcher sourceFetcher;
    private final ReferenceCatalog catalog;
    private final VerificationService verificationService;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public DataCollectionService(ReferenceSourceRepository sourceRepository,
                                 CollectedUpdateRepository updateRepository,
                                 UserRepository userRepository,
                                 SourceFetcher sourceFetcher,
                                 ReferenceCatalog catalog,
                                 VerificationService verificationService,
                                 ObjectMapper objectMapper,
                                 Clock clock,
                                 PlatformTransactionManager transactionManager) {
        this.sourceRepository = sourceRepository;
        this.updateRepository = updateRepository;
        this.userRepository = userRepository;
        this.sourceFetcher = sourceFetcher;
        this.catalog = catalog;
        this.verificationService = verificationService;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    // ---- sources ---------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<ReferenceSourceResponse> listSources(int page, int size) {
        return PageResponse.from(sourceRepository
                .findAll(PageRequest.of(page, size, Sort.by("name", "id")))
                .map(this::toResponse));
    }

    @Transactional
    public ReferenceSourceResponse createSource(ReferenceSourceRequest request) {
        return toResponse(sourceRepository.save(new ReferenceSource(
                request.name(), request.url(), request.dataType(),
                request.refreshIntervalDays(), request.paused())));
    }

    /** Updates waiting from the old type could not be applied, so the type is fixed. */
    @Transactional
    public ReferenceSourceResponse updateSource(UUID id, ReferenceSourceRequest request) {
        ReferenceSource source = requireSource(id);
        if (source.getDataType() != request.dataType()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The data type of a source cannot change. Add a new source instead.");
        }
        source.updateDetails(request.name(), request.url(), request.dataType(),
                request.refreshIntervalDays(), request.paused());
        return toResponse(source);
    }

    @Transactional
    public void deleteSource(UUID id) {
        sourceRepository.delete(requireSource(id));
    }

    // ---- collection ------------------------------------------------------

    /** Collects every source that is due. One failing source never stops the rest. */
    @Scheduled(cron = "${app.collection.cron:0 30 2 * * *}")
    public void collectDueSources() {
        Instant now = Instant.now(clock);
        for (ReferenceSource source : sourceRepository.findAll()) {
            if (!source.isDueForRefresh(now)) {
                continue;
            }
            try {
                collect(source.getId());
            } catch (RuntimeException exception) {
                log.warn("Collecting source {} failed: {}", source.getId(),
                        exception.getMessage());
            }
        }
    }

    /**
     * Downloads one source and queues its new and changed records. The download
     * runs outside any transaction so a slow site cannot hold a connection.
     */
    public CollectionResultResponse collect(UUID sourceId) {
        ReferenceSource source = requireSource(sourceId);
        try {
            JsonNode records = parse(sourceFetcher.fetch(source.getUrl()));
            return transaction.execute(status -> store(sourceId, records));
        } catch (ApiException exception) {
            transaction.executeWithoutResult(status ->
                    requireSource(sourceId).markFailed(exception.getMessage()));
            throw exception;
        }
    }

    private JsonNode parse(String body) {
        JsonNode records;
        try {
            records = objectMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The source did not return valid JSON.");
        }
        if (!records.isArray()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The source must return a JSON list of records.");
        }
        if (records.size() > MAX_RECORDS) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The source has more than %d records.".formatted(MAX_RECORDS));
        }
        return records;
    }

    private CollectionResultResponse store(UUID sourceId, JsonNode records) {
        ReferenceSource source = requireSource(sourceId);
        int waiting = 0;
        int unchanged = 0;
        int rejected = 0;
        int invalid = 0;

        Map<String, CollectedRecord> unique = new LinkedHashMap<>();
        for (JsonNode raw : records) {
            Optional<CollectedRecord> parsed = catalog.read(source.getDataType(), raw);
            if (parsed.isEmpty() || unique.put(parsed.get().key(), parsed.get()) != null) {
                invalid++;
            }
        }

        for (CollectedRecord collected : unique.values()) {
            Proposal proposal = catalog.compare(source.getDataType(), collected.payload());
            if (proposal.problem() != null) {
                invalid++;
                continue;
            }
            Optional<CollectedUpdate> previous = updateRepository
                    .findFirstBySourceIdAndRecordKeyOrderByCreatedAtDesc(
                            sourceId, collected.key());
            Optional<CollectedUpdate> pending = previous.filter(update ->
                    update.getStatus() == CollectedUpdateStatus.PENDING);

            if (proposal.changes().isEmpty()) {
                pending.ifPresent(updateRepository::delete);
                unchanged++;
            } else if (pending.isPresent()) {
                pending.get().refresh(collected.label(), collected.payload());
                waiting++;
            } else if (previous.filter(update ->
                    update.getStatus() == CollectedUpdateStatus.REJECTED
                            && update.getPayload().equals(collected.payload())).isPresent()) {
                rejected++;
            } else {
                updateRepository.save(new CollectedUpdate(source, collected.key(),
                        collected.label(), collected.payload()));
                waiting++;
            }
        }
        source.markRetrieved(Instant.now(clock));
        return new CollectionResultResponse(
                records.size(), waiting, unchanged, rejected, invalid);
    }

    // ---- review ----------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<CollectedUpdateResponse> listPendingUpdates(int page, int size) {
        return PageResponse.from(updateRepository
                .findByStatus(CollectedUpdateStatus.PENDING,
                        PageRequest.of(page, size, Sort.by("createdAt", "id")))
                .map(update -> {
                    Proposal proposal = catalog.compare(
                            update.getSource().getDataType(), update.getPayload());
                    return new CollectedUpdateResponse(
                            update.getId(),
                            update.getSource().getName(),
                            update.getSource().getDataType(),
                            update.getLabel(),
                            proposal.newRecord(),
                            proposal.changes(),
                            update.getUpdatedAt());
                }));
    }

    /** Applies the update to live data, or turns it down. Each is decided once. */
    @Transactional
    public void review(UUID adminId, UUID updateId, boolean approved) {
        CollectedUpdate update = updateRepository.findById(updateId)
                .orElseThrow(() -> new ResourceNotFoundException("Update not found"));
        if (update.getStatus() != CollectedUpdateStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "This update was already reviewed");
        }
        User reviewer = userRepository.getReferenceById(adminId);
        Instant now = Instant.now(clock);
        if (approved) {
            UUID targetId = catalog.apply(
                    update.getSource().getDataType(), update.getPayload());
            update.approve(targetId, reviewer, now);
            verificationService.recordApproval(update.getSource().getDataType(),
                    targetId, update.getSource(), reviewer);
        } else {
            update.reject(reviewer, now);
        }
    }

    private ReferenceSourceResponse toResponse(ReferenceSource source) {
        return ReferenceSourceResponse.from(source, updateRepository
                .countBySourceIdAndStatus(source.getId(), CollectedUpdateStatus.PENDING));
    }

    private ReferenceSource requireSource(UUID id) {
        return sourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Source not found"));
    }
}
