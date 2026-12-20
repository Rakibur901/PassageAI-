package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UniversityDetailResponse;
import com.PassageAI.backend.dto.UniversityFiltersResponse;
import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.UniversityRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UniversityServiceTest {

    @Mock
    private UniversityRepository universityRepository;

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private ApplicantProfileRepository applicantProfileRepository;

    @InjectMocks
    private UniversityService universityService;

    @Test
    void searchTreatsBlankFiltersAsMissing() {
        when(universityRepository.search(isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(Pageable.class))).thenReturn(Page.empty());

        universityService.search(0, 12, "  ", "  ", "  ", "  ", null, null, "  ");

        verify(universityRepository).search(isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void searchOrdersByRankingWithUnrankedLastThenName() {
        when(universityRepository.search(any(), any(), any(), any(), any(), any(), any(),
                any(Pageable.class))).thenReturn(Page.empty());

        universityService.search(0, 12, null, null, null, null, null, null, null);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(universityRepository).search(isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), pageable.capture());
        assertThat(pageable.getValue().getSort().getOrderFor("ranking"))
                .isNotNull()
                .matches(order -> order.isAscending() && order.getNullHandling()
                        == org.springframework.data.domain.Sort.NullHandling.NULLS_LAST);
        assertThat(pageable.getValue().getSort().getOrderFor("name"))
                .isNotNull()
                .matches(order -> order.isAscending());
    }

    @Test
    void searchRequiresACurrencyWhenTuitionLimitIsSet() {
        ApiException exception = assertThrows(ApiException.class,
                () -> universityService.search(0, 12, null, null, null, null, null,
                        new BigDecimal("30000"), "  "));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Currency is required");
        verifyNoInteractions(universityRepository);
    }

    @Test
    void searchRejectsAnInvalidCurrency() {
        ApiException exception = assertThrows(ApiException.class,
                () -> universityService.search(0, 12, null, null, null, null, null,
                        new BigDecimal("30000"), "dollars"));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("three-letter");
        verifyNoInteractions(universityRepository);
    }

    @Test
    void searchRejectsANegativeTuitionLimit() {
        assertThrows(ApiException.class,
                () -> universityService.search(0, 12, null, null, null, null, null,
                        new BigDecimal("-1"), "USD"));
        verifyNoInteractions(universityRepository);
    }

    @Test
    void searchNormalisesKeywordAndCurrency() {
        when(universityRepository.search(eq("data"), eq("Canada"), eq("Toronto"), eq("science"),
                eq(DegreeLevel.MASTER), eq(new BigDecimal("40000")), eq("CAD"),
                any(Pageable.class))).thenReturn(Page.empty());

        universityService.search(0, 12, "  data ", " Canada ", " Toronto ", " science ",
                DegreeLevel.MASTER, new BigDecimal("40000"), " cad ");

        verify(universityRepository).search(eq("data"), eq("Canada"), eq("Toronto"),
                eq("science"), eq(DegreeLevel.MASTER), eq(new BigDecimal("40000")), eq("CAD"),
                any(Pageable.class));
    }

    @Test
    void searchAddsProgramCountAndFromTuition() {
        University first = university(UUID.randomUUID(), "Alpha University", "Canada",
                "Toronto", 10);
        University second = university(UUID.randomUUID(), "Beta University", "Canada",
                "Ottawa", null);
        Pageable pageable = Pageable.ofSize(12);
        when(universityRepository.search(any(), any(), any(), any(), any(), any(), any(),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(first, second), pageable, 2));

        Program firstCheap = program(first, "MSc Data Science", new BigDecimal("22000"), "CAD",
                null, null);
        Program firstExpensive = program(first, "MBA", new BigDecimal("55000"), "CAD",
                null, null);
        Program secondOnly = program(second, "BSc Nursing", new BigDecimal("30000"), "USD",
                null, null);
        when(programRepository.findByUniversityIdInOrderByUniversityIdAscTuitionPerYearAsc(
                anyCollection())).thenReturn(List.of(firstCheap, firstExpensive, secondOnly));

        PageResponse<UniversitySummaryResponse> result =
                universityService.search(0, 12, null, null, null, null, null, null, null);

        assertThat(result.content()).extracting(UniversitySummaryResponse::name)
                .containsExactly("Alpha University", "Beta University");
        assertThat(result.content().get(0).programCount()).isEqualTo(2);
        assertThat(result.content().get(0).minTuitionPerYear())
                .isEqualByComparingTo("22000");
        assertThat(result.content().get(0).tuitionCurrency()).isEqualTo("CAD");
        assertThat(result.content().get(1).programCount()).isEqualTo(1);
        assertThat(result.content().get(1).minTuitionPerYear())
                .isEqualByComparingTo("30000");
        assertThat(result.content().get(1).tuitionCurrency()).isEqualTo("USD");
    }

    @Test
    void detailReturns404WhenTheUniversityDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(universityRepository.findById(id)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> universityService.detail(id, UUID.randomUUID()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void detailHidesInactiveUniversities() {
        UUID id = UUID.randomUUID();
        University inactive = new University("Old University", "Germany", "Berlin", null, 5,
                null, false);
        ReflectionTestUtils.setField(inactive, "id", id);
        when(universityRepository.findById(id)).thenReturn(Optional.of(inactive));

        assertThrows(ResourceNotFoundException.class,
                () -> universityService.detail(id, UUID.randomUUID()));
    }

    @Test
    void detailEvaluatesEachProgrammeAgainstTheProfile() {
        UUID universityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        University university = university(universityId, "Alpha University", "United Kingdom",
                "Manchester", 20);
        when(universityRepository.findById(universityId)).thenReturn(Optional.of(university));

        Program reachable = program(university, "MSc Computing", new BigDecimal("30000"), "GBP",
                new BigDecimal("3.20"), new BigDecimal("6.5"));
        Program tough = program(university, "MSc Finance", new BigDecimal("33000"), "GBP",
                new BigDecimal("3.80"), new BigDecimal("7.5"));
        when(programRepository.findByUniversityIdOrderByTuitionPerYearAscNameAsc(universityId))
                .thenReturn(List.of(reachable, tough));
        when(applicantProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profileWith(3.50, new BigDecimal("4.0"), 7.0)));

        UniversityDetailResponse detail = universityService.detail(universityId, userId);

        assertThat(detail.programs()).hasSize(2);
        assertThat(detail.programs().get(0).eligible()).isTrue();
        assertThat(detail.programs().get(0).eligibilityGaps()).isEmpty();
        assertThat(detail.programs().get(1).eligible()).isFalse();
        assertThat(detail.programs().get(1).eligibilityGaps())
                .anyMatch(gap -> gap.contains("GPA"));
        assertThat(detail.programs().get(1).eligibilityGaps())
                .anyMatch(gap -> gap.contains("English"));
    }

    @Test
    void detailWithoutAProfileLeavesEligibilityUnknown() {
        UUID universityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        University university = university(universityId, "Alpha University", "Germany", "Munich",
                30);
        when(universityRepository.findById(universityId)).thenReturn(Optional.of(university));
        when(programRepository.findByUniversityIdOrderByTuitionPerYearAscNameAsc(universityId))
                .thenReturn(List.of(program(university, "MSc Informatics",
                        new BigDecimal("0"), "EUR", new BigDecimal("3.00"),
                        new BigDecimal("6.5"))));
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        UniversityDetailResponse detail = universityService.detail(universityId, userId);

        assertThat(detail.programs().get(0).eligible()).isNull();
        assertThat(detail.programs().get(0).eligibilityGaps())
                .anyMatch(gap -> gap.contains("profile"));
    }

    @Test
    void compareRejectsFewerThanTwoUniversities() {
        ApiException exception = assertThrows(ApiException.class,
                () -> universityService.compare(List.of(UUID.randomUUID()), UUID.randomUUID()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("between 2 and 4");
        verifyNoInteractions(universityRepository);
    }

    @Test
    void compareRejectsMoreThanFourUniversities() {
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID());

        assertThrows(ApiException.class,
                () -> universityService.compare(ids, UUID.randomUUID()));
        verifyNoInteractions(universityRepository);
    }

    @Test
    void compareRejectsNullIds() {
        assertThatThrownBy(() -> universityService.compare(null, UUID.randomUUID()))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(universityRepository);
    }

    @Test
    void compareDedupesAndPreservesRequestOrder() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        University first = university(firstId, "Alpha University", "Canada", "Toronto", 10);
        University second = university(secondId, "Beta University", "Canada", "Ottawa", 20);
        when(universityRepository.findAllById(List.of(secondId, firstId)))
                .thenReturn(List.of(first, second));
        when(programRepository.findByUniversityIdOrderByTuitionPerYearAscNameAsc(any()))
                .thenReturn(List.of());
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.empty());

        List<UniversityDetailResponse> result = universityService.compare(
                List.of(secondId, firstId, secondId), UUID.randomUUID());

        assertThat(result).extracting(UniversityDetailResponse::name)
                .containsExactly("Beta University", "Alpha University");
    }

    @Test
    void compareReturns404WhenAnInactiveUniversityIsRequested() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        University first = university(firstId, "Alpha University", "Canada", "Toronto", 10);
        University inactive = new University("Closed University", "Canada", "Toronto", null, 9,
                null, false);
        ReflectionTestUtils.setField(inactive, "id", secondId);
        when(universityRepository.findAllById(List.of(firstId, secondId)))
                .thenReturn(List.of(first, inactive));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> universityService.compare(List.of(firstId, secondId), UUID.randomUUID()));

        assertThat(exception.getMessage()).contains("not found");
    }

    @Test
    void filtersComeStraightFromTheCatalog() {
        when(universityRepository.findDistinctCountries())
                .thenReturn(List.of("Australia", "Canada"));
        when(universityRepository.findDistinctCities())
                .thenReturn(List.of("Melbourne", "Toronto"));
        when(universityRepository.findDistinctProgramFields())
                .thenReturn(List.of("Computer Science", "Nursing"));

        UniversityFiltersResponse filters = universityService.filters();

        assertThat(filters.countries()).containsExactly("Australia", "Canada");
        assertThat(filters.cities()).containsExactly("Melbourne", "Toronto");
        assertThat(filters.programFields())
                .containsExactly("Computer Science", "Nursing");
    }

    private static University university(UUID id, String name, String country, String city,
                                         Integer ranking) {
        University university = new University(name, country, city, "https://example.edu",
                ranking, "A university.", true);
        ReflectionTestUtils.setField(university, "id", id);
        return university;
    }

    private static Program program(University university, String name, BigDecimal tuition,
                                   String currency, BigDecimal minGpa,
                                   BigDecimal minLanguageScore) {
        Program program = new Program(university, name, DegreeLevel.MASTER, "Computer Science",
                12, tuition, currency, minGpa, minLanguageScore, "September 2027",
                LocalDate.of(2027, 5, 31));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        return program;
    }

    private static ApplicantProfile profileWith(double gpa, BigDecimal scale,
                                                double languageScore) {
        ApplicantProfile profile = new ApplicantProfile(
                new User("applicant@example.com", "hash", Role.APPLICANT), "Test Applicant");
        profile.addEducation(new Education("Test University", DegreeLevel.BACHELOR,
                "Computer Science", "Bangladesh", LocalDate.of(2021, 1, 1),
                LocalDate.of(2025, 1, 1), BigDecimal.valueOf(gpa), scale));
        profile.addLanguageTest(new LanguageTest(LanguageTestType.IELTS,
                BigDecimal.valueOf(languageScore), LocalDate.of(2026, 1, 1),
                LocalDate.of(2028, 1, 1)));
        return profile;
    }
}
