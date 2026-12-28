package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.CollectedUpdateResponse;
import com.PassageAI.backend.dto.CollectionResultResponse;
import com.PassageAI.backend.dto.FieldChange;
import com.PassageAI.backend.dto.ReferenceSourceRequest;
import com.PassageAI.backend.dto.UniversityRequest;
import com.PassageAI.backend.dto.UniversityResponse;
import com.PassageAI.backend.entity.CollectedUpdate;
import com.PassageAI.backend.entity.CollectedUpdateStatus;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.ReferenceSource;
import com.PassageAI.backend.entity.SourceStatus;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.CollectedUpdateRepository;
import com.PassageAI.backend.repository.HospitalRepository;
import com.PassageAI.backend.repository.OccupationRepository;
import com.PassageAI.backend.repository.ReferenceSourceRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import jakarta.validation.Validation;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class DataCollectionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-28T08:00:00Z");
    private static final UUID ADMIN = UUID.randomUUID();
    private static final String LIVE = """
            [{"name": "king's college london", "country": "United Kingdom", "ranking": %d}]""";

    @Mock
    private ReferenceSourceRepository sourceRepository;
    @Mock
    private CollectedUpdateRepository updateRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SourceFetcher sourceFetcher;
    @Mock
    private AdminReferenceService admin;
    @Mock
    private VerificationService verificationService;
    @Mock
    private UniversityRepository universities;

    private final List<CollectedUpdate> stored = new ArrayList<>();
    private ReferenceSource source;
    private University university;
    private DataCollectionService service;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        ReferenceCatalog catalog = new ReferenceCatalog(admin, universities,
                mock(ScholarshipRepository.class), mock(OccupationRepository.class),
                mock(HospitalRepository.class), mock(VisaRequirementRepository.class),
                mapper, Validation.buildDefaultValidatorFactory().getValidator());
        service = new DataCollectionService(sourceRepository, updateRepository,
                userRepository, sourceFetcher, catalog, verificationService, mapper,
                Clock.fixed(NOW, ZoneOffset.UTC), mock(PlatformTransactionManager.class));

        source = new ReferenceSource("Feed", "https://example.com/feed.json",
                ReferenceDataType.UNIVERSITY, 7, false);
        ReflectionTestUtils.setField(source, "id", UUID.randomUUID());
        lenient().when(sourceRepository.findById(source.getId()))
                .thenReturn(Optional.of(source));

        university = new University("King's College London", "United Kingdom", "London",
                "https://kcl.ac.uk", 40, "Edited by an admin", true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        lenient().when(universities.findFirstByNameIgnoreCaseAndCountryIgnoreCase(
                "king's college london", "United Kingdom")).thenReturn(Optional.of(university));
        lenient().when(admin.getUniversity(university.getId()))
                .thenAnswer(call -> UniversityResponse.from(university));

        lenient().when(updateRepository.save(any())).thenAnswer(call -> {
            CollectedUpdate update = call.getArgument(0);
            ReflectionTestUtils.setField(update, "id", UUID.randomUUID());
            stored.add(update);
            return update;
        });
        lenient().when(updateRepository.findFirstBySourceIdAndRecordKeyOrderByCreatedAtDesc(
                any(), any())).thenAnswer(call -> stored.reversed().stream()
                .filter(update -> update.getRecordKey().equals(call.getArgument(1)))
                .findFirst());
        lenient().when(updateRepository.findById(any())).thenAnswer(call -> stored.stream()
                .filter(update -> update.getId().equals(call.getArgument(0))).findFirst());
    }

    @Test
    void newChangedUnchangedAndInvalidRecordsAreSorted() {
        CollectionResultResponse result = collect("""
                [{"name": "New University", "country": "Canada", "city": "Toronto"},
                 {"name": "king's college london", "country": "United Kingdom", "ranking": 40},
                 {"name": "No City University", "country": "Canada"},
                 {"name": "Bad Rank", "country": "Canada", "city": "Ottawa", "ranking": "high"},
                 {"country": "Canada"}, 7]""");

        assertThat(result).isEqualTo(new CollectionResultResponse(6, 1, 1, 0, 4));
        assertThat(stored).extracting(CollectedUpdate::getLabel)
                .containsExactly("New University, Canada");
        assertThat(source.getLastRetrievedAt()).isEqualTo(NOW);
        verify(admin, never()).createUniversity(any());
        verify(admin, never()).updateUniversity(any(), any());
    }

    @Test
    void theReviewShowsOnlyWhatChanges() {
        collect(LIVE.formatted(35));
        when(updateRepository.findByStatus(any(), any())).thenReturn(new PageImpl<>(stored));

        CollectedUpdateResponse update =
                service.listPendingUpdates(0, 20).content().getFirst();

        assertThat(update.newRecord()).isFalse();
        assertThat(update.changes()).containsExactly(
                new FieldChange("ranking", "40", "35"));
    }

    @Test
    void approvingKeepsFieldsTheSourceDidNotSend() {
        collect(LIVE.formatted(35));

        service.review(ADMIN, stored.getFirst().getId(), true);

        ArgumentCaptor<UniversityRequest> request =
                ArgumentCaptor.forClass(UniversityRequest.class);
        verify(admin).updateUniversity(
                eq(university.getId()), request.capture());
        assertThat(request.getValue().ranking()).isEqualTo(35);
        assertThat(request.getValue().name()).isEqualTo("King's College London");
        assertThat(request.getValue().city()).isEqualTo("London");
        assertThat(request.getValue().description()).isEqualTo("Edited by an admin");
        assertThat(stored.getFirst().getStatus()).isEqualTo(CollectedUpdateStatus.APPROVED);
        assertThat(stored.getFirst().getTargetId()).isEqualTo(university.getId());
        verify(verificationService).recordApproval(eq(ReferenceDataType.UNIVERSITY),
                eq(university.getId()), eq(source), any());
    }

    @Test
    void anUpdateIsReviewedOnce() {
        collect(LIVE.formatted(35));
        UUID id = stored.getFirst().getId();
        service.review(ADMIN, id, false);

        assertThatThrownBy(() -> service.review(ADMIN, id, true))
                .isInstanceOfSatisfying(ApiException.class, exception ->
                        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(admin, never()).updateUniversity(any(), any());
    }

    @Test
    void aRejectedRecordOnlyComesBackWhenItsContentChanges() {
        collect(LIVE.formatted(35));
        service.review(ADMIN, stored.getFirst().getId(), false);

        assertThat(collect(LIVE.formatted(35)).previouslyRejected()).isEqualTo(1);
        assertThat(stored).hasSize(1);
        assertThat(collect(LIVE.formatted(30)).waitingForReview()).isEqualTo(1);
        assertThat(stored).hasSize(2);
        verifyNoInteractions(verificationService);
    }

    @Test
    void collectingAgainRefreshesTheWaitingUpdate() {
        collect(LIVE.formatted(35));
        collect(LIVE.formatted(30));

        assertThat(stored).hasSize(1);
        assertThat(stored.getFirst().getPayload()).contains("30");
    }

    @Test
    void failuresAreRecordedOnTheSource() {
        assertThatThrownBy(() -> collect("<html></html>"))
                .isInstanceOf(ApiException.class).hasMessageContaining("valid JSON");
        assertThat(source.getStatus()).isEqualTo(SourceStatus.FAILED);
        assertThat(source.getLastError()).contains("valid JSON");

        assertThatThrownBy(() -> collect("{}")).hasMessageContaining("list of records");

        collect("[]");
        assertThat(source.getStatus()).isEqualTo(SourceStatus.ACTIVE);
        assertThat(source.getLastError()).isNull();
    }

    @Test
    void theJobSkipsSourcesThatAreNotDueAndSurvivesFailures() {
        ReferenceSource paused = new ReferenceSource("Paused", "https://example.com/p",
                ReferenceDataType.UNIVERSITY, 7, true);
        ReferenceSource fresh = new ReferenceSource("Fresh", "https://example.com/f",
                ReferenceDataType.UNIVERSITY, 7, false);
        fresh.markRetrieved(NOW.minus(Duration.ofDays(6)));
        when(sourceRepository.findAll()).thenReturn(List.of(paused, fresh, source));
        when(sourceFetcher.fetch(source.getUrl())).thenThrow(
                new ApiException(HttpStatus.BAD_GATEWAY, "Down"));

        service.collectDueSources();

        verify(sourceFetcher, never()).fetch("https://example.com/p");
        verify(sourceFetcher, never()).fetch("https://example.com/f");
        assertThat(source.getStatus()).isEqualTo(SourceStatus.FAILED);
        assertThat(fresh.isDueForRefresh(NOW.plus(Duration.ofDays(1)))).isTrue();
    }

    @Test
    void theDataTypeOfASourceIsFixed() {
        assertThatThrownBy(() -> service.updateSource(source.getId(),
                new ReferenceSourceRequest("Feed", "https://example.com/feed.json",
                        ReferenceDataType.HOSPITAL, 7, false)))
                .isInstanceOf(ApiException.class);
    }

    private CollectionResultResponse collect(String body) {
        when(sourceFetcher.fetch(source.getUrl())).thenReturn(body);
        return service.collect(source.getId());
    }
}
