package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ScholarshipFiltersResponse;
import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ScholarshipRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ScholarshipServiceTest {

    @Mock
    private ScholarshipRepository scholarshipRepository;

    @InjectMocks
    private ScholarshipService scholarshipService;

    @Test
    void searchTreatsBlankFiltersAsMissing() {
        when(scholarshipRepository.search(isNull(), isNull(), isNull(), isNull(),
                eq(ScholarshipService.NO_DEADLINE_LIMIT), eq(false), any(LocalDate.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        scholarshipService.search(0, 12, "  ", "  ", null, null, null, false);

        verify(scholarshipRepository).search(isNull(), isNull(), isNull(), isNull(),
                eq(ScholarshipService.NO_DEADLINE_LIMIT), eq(false), any(LocalDate.class),
                any(Pageable.class));
    }

    @Test
    void searchNormalisesTheKeywordAndCountry() {
        when(scholarshipRepository.search(any(), any(), any(), any(), any(), anyBoolean(),
                any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        scholarshipService.search(0, 12, "  chevening ", " United Kingdom ",
                FundingType.FULL, DegreeLevel.MASTER, LocalDate.of(2027, 1, 31), true);

        verify(scholarshipRepository).search(eq("chevening"), eq("United Kingdom"),
                eq(FundingType.FULL), eq(DegreeLevel.MASTER),
                eq(LocalDate.of(2027, 1, 31)), eq(true), any(LocalDate.class),
                any(Pageable.class));
    }

    @Test
    void searchOrdersByDeadlineThenName() {
        when(scholarshipRepository.search(any(), any(), any(), any(), any(), anyBoolean(),
                any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        scholarshipService.search(0, 12, null, null, null, null, null, false);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(scholarshipRepository).search(isNull(), isNull(), isNull(), isNull(),
                eq(ScholarshipService.NO_DEADLINE_LIMIT), eq(false), any(LocalDate.class),
                pageable.capture());

        Sort sort = pageable.getValue().getSort();
        assertThat(sort.getOrderFor("deadline"))
                .isNotNull()
                .matches(order -> order.isAscending());
        assertThat(sort.getOrderFor("name"))
                .isNotNull()
                .matches(order -> order.isAscending());
    }

    @Test
    void searchMarksAnOpenDeadlineInsideTheWindowAsClosingSoon() {
        LocalDate today = LocalDate.now();
        Scholarship scholarship = scholarship("Chevening", today.plusDays(10));
        when(scholarshipRepository.search(any(), any(), any(), any(), any(), anyBoolean(),
                any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(scholarship)));

        ScholarshipSummaryResponse response =
                scholarshipService.search(0, 12, null, null, null, null, null, false)
                        .content()
                        .getFirst();

        assertThat(response.open()).isTrue();
        assertThat(response.closingSoon()).isTrue();
        assertThat(response.daysUntilDeadline()).isEqualTo(10);
    }

    @Test
    void searchMarksAPastDeadlineAsClosedAndNotClosingSoon() {
        LocalDate today = LocalDate.now();
        Scholarship scholarship = scholarship("Old Award", today.minusDays(1));
        when(scholarshipRepository.search(any(), any(), any(), any(), any(), anyBoolean(),
                any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(scholarship)));

        ScholarshipSummaryResponse response =
                scholarshipService.search(0, 12, null, null, null, null, null, false)
                        .content()
                        .getFirst();

        assertThat(response.open()).isFalse();
        assertThat(response.closingSoon()).isFalse();
        assertThat(response.daysUntilDeadline()).isEqualTo(-1);
    }

    @Test
    void searchDoesNotFlagADistantDeadlineAsClosingSoon() {
        LocalDate today = LocalDate.now();
        Scholarship scholarship = scholarship(
                "Later Award", today.plusDays(ScholarshipService.CLOSING_SOON_DAYS + 1));
        when(scholarshipRepository.search(any(), any(), any(), any(), any(), anyBoolean(),
                any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(scholarship)));

        ScholarshipSummaryResponse response =
                scholarshipService.search(0, 12, null, null, null, null, null, false)
                        .content()
                        .getFirst();

        assertThat(response.open()).isTrue();
        assertThat(response.closingSoon()).isFalse();
    }

    @Test
    void detailReturnsTheScholarshipWithItsUniversity() {
        University university = university("University of Melbourne");
        Scholarship scholarship = scholarship(
                "Melbourne International", LocalDate.now().plusDays(30), university);
        when(scholarshipRepository.findById(scholarship.getId()))
                .thenReturn(Optional.of(scholarship));

        ScholarshipSummaryResponse response = scholarshipService.detail(scholarship.getId());

        assertThat(response.name()).isEqualTo("Melbourne International");
        assertThat(response.universityId()).isEqualTo(university.getId());
        assertThat(response.universityName()).isEqualTo("University of Melbourne");
        assertThat(response.fundingType()).isEqualTo(FundingType.PARTIAL);
    }

    @Test
    void detailOfAnUnknownScholarshipReturns404() {
        UUID id = UUID.randomUUID();
        when(scholarshipRepository.findById(id)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> scholarshipService.detail(id));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void comparePreservesRequestOrderAndDeduplicates() {
        Scholarship first = scholarship("Alpha", LocalDate.now().plusDays(10));
        Scholarship second = scholarship("Beta", LocalDate.now().plusDays(20));
        when(scholarshipRepository.findAllById(List.of(second.getId(), first.getId())))
                .thenReturn(List.of(first, second));

        List<ScholarshipSummaryResponse> result = scholarshipService.compare(
                List.of(second.getId(), second.getId(), first.getId()));

        assertThat(result).extracting(ScholarshipSummaryResponse::name)
                .containsExactly("Beta", "Alpha");
        verify(scholarshipRepository).findAllById(List.of(second.getId(), first.getId()));
    }

    @Test
    void compareRejectsFewerThanTwoIds() {
        ApiException exception = assertThrows(ApiException.class,
                () -> scholarshipService.compare(List.of(UUID.randomUUID())));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("between 2 and 4");
        verifyNoInteractions(scholarshipRepository);
    }

    @Test
    void compareRejectsMoreThanFourIds() {
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID());

        ApiException exception = assertThrows(ApiException.class,
                () -> scholarshipService.compare(ids));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(scholarshipRepository);
    }

    @Test
    void compareWithAMissingIdReturns404() {
        Scholarship first = scholarship("Alpha", LocalDate.now().plusDays(10));
        when(scholarshipRepository.findAllById(anyList())).thenReturn(List.of(first));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> scholarshipService.compare(List.of(first.getId(), UUID.randomUUID())));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void filtersExposeCountriesAndProviders() {
        when(scholarshipRepository.findDistinctCountries())
                .thenReturn(List.of("Australia", "United Kingdom"));
        when(scholarshipRepository.findDistinctProviders())
                .thenReturn(List.of("UK Government (FCDO)", "University of Melbourne"));

        ScholarshipFiltersResponse response = scholarshipService.filters();

        assertThat(response.countries()).containsExactly("Australia", "United Kingdom");
        assertThat(response.providers()).containsExactly(
                "UK Government (FCDO)", "University of Melbourne");
    }

    private static Scholarship scholarship(String name, LocalDate deadline) {
        return scholarship(name, deadline, null);
    }

    private static Scholarship scholarship(String name, LocalDate deadline,
                                           University university) {
        Scholarship scholarship = new Scholarship(name, "Test Provider", "United Kingdom",
                university, FundingType.PARTIAL, new BigDecimal("10000.00"), "GBP",
                DegreeLevel.MASTER, "Strong academic record.", deadline, null);
        ReflectionTestUtils.setField(scholarship, "id", UUID.randomUUID());
        return scholarship;
    }

    private static University university(String name) {
        University university = new University(name, "Australia", "Melbourne", null, 5, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        return university;
    }
}
