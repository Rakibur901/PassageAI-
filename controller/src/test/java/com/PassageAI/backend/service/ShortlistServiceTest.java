package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.ShortlistedUniversity;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ShortlistedUniversityRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ShortlistServiceTest {

    @Mock
    private ShortlistedUniversityRepository shortlistRepository;

    @Mock
    private ApplicantProfileRepository applicantProfileRepository;

    @Mock
    private UniversityRepository universityRepository;

    @Mock
    private UniversityService universityService;

    @InjectMocks
    private ShortlistService shortlistService;

    @Test
    void listIsEmptyWhenTheProfileDoesNotExistYet() {
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.empty());

        assertThat(shortlistService.list(UUID.randomUUID())).isEmpty();
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void listKeepsTheRepositoryOrder() {
        UUID userId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        University first = university("Alpha University");
        University second = university("Beta University");
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(shortlistRepository.findByProfileIdOrderByCreatedAtDesc(profile.getId()))
                .thenReturn(List.of(new ShortlistedUniversity(profile, second),
                        new ShortlistedUniversity(profile, first)));
        List<UniversitySummaryResponse> expected = List.of(
                UniversitySummaryResponse.from(second, 1, null, null),
                UniversitySummaryResponse.from(first, 1, null, null));
        when(universityService.summaries(List.of(second, first))).thenReturn(expected);

        List<UniversitySummaryResponse> result = shortlistService.list(userId);

        assertThat(result).extracting(UniversitySummaryResponse::name)
                .containsExactly("Beta University", "Alpha University");
        verify(universityService).summaries(List.of(second, first));
    }

    @Test
    void addingWithoutAProfileReturns404() {
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.add(UUID.randomUUID(), UUID.randomUUID()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).contains("profile");
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void addingAnUnknownOrInactiveUniversityReturns404() {
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.of(profile));
        when(universityRepository.existsByIdAndActiveTrue(any())).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.add(UUID.randomUUID(), UUID.randomUUID()));
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void addingUsesTheAtomicInsert() {
        UUID userId = UUID.randomUUID();
        UUID universityId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(universityRepository.existsByIdAndActiveTrue(universityId)).thenReturn(true);

        shortlistService.add(userId, universityId);

        ArgumentCaptor<UUID> profileId = ArgumentCaptor.forClass(UUID.class);
        verify(shortlistRepository).insertIfMissing(any(), profileId.capture(), eq(universityId));
        assertThat(profileId.getValue()).isEqualTo(profile.getId());
    }

    @Test
    void removingWithoutAProfileReturns404() {
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.remove(UUID.randomUUID(), UUID.randomUUID()));
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void removingAnUnknownUniversityReturns404() {
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.of(profile));
        when(universityRepository.existsById(any())).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.remove(UUID.randomUUID(), UUID.randomUUID()));
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void removingAShortlistedUniversityDeletesIt() {
        UUID userId = UUID.randomUUID();
        UUID universityId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        ShortlistedUniversity row = new ShortlistedUniversity(profile, university("Alpha"));
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(universityRepository.existsById(universityId)).thenReturn(true);
        when(shortlistRepository.findByProfileIdAndUniversityId(profile.getId(), universityId))
                .thenReturn(Optional.of(row));

        shortlistService.remove(userId, universityId);

        verify(shortlistRepository).delete(row);
    }

    @Test
    void removingSomethingNotOnTheShortlistIsANoOp() {
        UUID userId = UUID.randomUUID();
        UUID universityId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(universityRepository.existsById(universityId)).thenReturn(true);
        when(shortlistRepository.findByProfileIdAndUniversityId(profile.getId(), universityId))
                .thenReturn(Optional.empty());

        shortlistService.remove(userId, universityId);

        verify(shortlistRepository, never()).delete(any());
    }

    private static ApplicantProfile profile() {
        ApplicantProfile profile = new ApplicantProfile(
                new User("applicant@example.com", "hash", Role.APPLICANT), "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        return profile;
    }

    private static University university(String name) {
        University university = new University(name, "Canada", "Toronto", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        return university;
    }
}
