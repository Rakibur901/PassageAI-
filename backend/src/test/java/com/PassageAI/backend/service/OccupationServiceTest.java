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

import com.PassageAI.backend.dto.OccupationFiltersResponse;
import com.PassageAI.backend.dto.OccupationResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.Occupation;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.OccupationRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OccupationServiceTest {

    @Mock
    private OccupationRepository occupationRepository;

    @InjectMocks
    private OccupationService occupationService;

    @Test
    void searchTreatsBlankFiltersAsMissingAndUsesEveryLevel() {
        when(occupationRepository.search(isNull(), isNull(), isNull(), isNull(),
                anyCollection(), any(Pageable.class))).thenReturn(Page.empty());

        occupationService.search(0, 12, "   ", "  ", "  ", null, null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<DegreeLevel>> levels =
                ArgumentCaptor.forClass(Collection.class);
        verify(occupationRepository).search(isNull(), isNull(), isNull(), isNull(),
                levels.capture(), any(Pageable.class));
        assertThat(levels.getValue()).containsExactly(DegreeLevel.values());
    }

    @Test
    void searchIncludesOnlyLevelsAtOrBelowTheApplicantsQualification() {
        when(occupationRepository.search(isNull(), isNull(), isNull(), eq(DemandLevel.HIGH),
                anyCollection(), any(Pageable.class))).thenReturn(Page.empty());

        occupationService.search(0, 12, null, null, null, DegreeLevel.BACHELOR, DemandLevel.HIGH);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<DegreeLevel>> levels =
                ArgumentCaptor.forClass(Collection.class);
        verify(occupationRepository).search(isNull(), isNull(), isNull(), eq(DemandLevel.HIGH),
                levels.capture(), any(Pageable.class));
        assertThat(levels.getValue()).containsExactly(
                DegreeLevel.HIGH_SCHOOL, DegreeLevel.DIPLOMA, DegreeLevel.BACHELOR);
    }

    @Test
    void searchPassesTrimmedKeywordSkillAndCountry() {
        when(occupationRepository.search(eq("data"), eq("SQL"), eq("Canada"),
                isNull(), anyCollection(), any(Pageable.class))).thenReturn(Page.empty());

        occupationService.search(0, 12, "  data  ", " SQL ", " Canada ", null, null);

        verify(occupationRepository).search(eq("data"), eq("SQL"), eq("Canada"),
                isNull(), anyCollection(), any(Pageable.class));
    }

    @Test
    void getReturns404WhenTheOccupationDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(occupationRepository.findById(id)).thenReturn(java.util.Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> occupationService.get(id));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("Occupation not found");
    }

    @Test
    void compareRejectsFewerThanTwoOccupations() {
        ApiException exception = assertThrows(ApiException.class,
                () -> occupationService.compare(List.of(UUID.randomUUID())));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("between 2 and 4");
        verifyNoInteractions(occupationRepository);
    }

    @Test
    void compareRejectsMoreThanFourOccupations() {
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID());

        assertThrows(ApiException.class, () -> occupationService.compare(ids));
        verifyNoInteractions(occupationRepository);
    }

    @Test
    void compareCollapsesDuplicateIds() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(occupationRepository.findAllById(List.of(first, second)))
                .thenReturn(List.of(occupation(second, "Nurse"), occupation(first, "Engineer")));

        List<OccupationResponse> result =
                occupationService.compare(List.of(first, second, first));

        assertThat(result).extracting(OccupationResponse::title)
                .containsExactly("Engineer", "Nurse");
    }

    @Test
    void compareReturns404WhenOneOccupationIsMissing() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(occupationRepository.findAllById(List.of(first, second)))
                .thenReturn(List.of(occupation(first, "Engineer")));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> occupationService.compare(List.of(first, second)));

        assertThat(exception.getMessage()).contains("not found");
    }

    @Test
    void compareKeepsTheRequestedOrder() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(occupationRepository.findAllById(List.of(second, first)))
                .thenReturn(List.of(occupation(first, "Engineer"), occupation(second, "Nurse")));

        List<OccupationResponse> result = occupationService.compare(List.of(second, first));

        assertThat(result).extracting(OccupationResponse::title)
                .containsExactly("Nurse", "Engineer");
    }

    @Test
    void compareRejectsNullIds() {
        assertThatThrownBy(() -> occupationService.compare(null))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(occupationRepository);
    }

    @Test
    void filtersComeStraightFromTheCatalog() {
        when(occupationRepository.findDistinctSkills()).thenReturn(List.of("Java", "SQL"));
        when(occupationRepository.findDistinctCountries()).thenReturn(List.of("Canada", "Germany"));

        OccupationFiltersResponse filters = occupationService.filters();

        assertThat(filters.skills()).containsExactly("Java", "SQL");
        assertThat(filters.countries()).containsExactly("Canada", "Germany");
    }

    private static Occupation occupation(UUID id, String title) {
        Occupation occupation = new Occupation(
                title, null, null, List.of("Java"), DegreeLevel.BACHELOR, DemandLevel.HIGH,
                null, null, "United States");
        ReflectionTestUtils.setField(occupation, "id", id);
        return occupation;
    }
}
