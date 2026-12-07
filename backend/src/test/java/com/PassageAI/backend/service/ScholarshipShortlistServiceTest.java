package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.ShortlistedScholarship;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.ShortlistedScholarshipRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ScholarshipShortlistServiceTest {

    @Mock
    private ShortlistedScholarshipRepository shortlistRepository;

    @Mock
    private ApplicantProfileRepository applicantProfileRepository;

    @Mock
    private ScholarshipRepository scholarshipRepository;

    @Mock
    private ScholarshipService scholarshipService;

    @InjectMocks
    private ScholarshipShortlistService shortlistService;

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
        Scholarship first = scholarship("Alpha Award");
        Scholarship second = scholarship("Beta Award");
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(shortlistRepository.findByProfileIdOrderByCreatedAtDesc(profile.getId()))
                .thenReturn(List.of(new ShortlistedScholarship(profile, second),
                        new ShortlistedScholarship(profile, first)));
        List<ScholarshipSummaryResponse> expected = List.of(
                scholarshipResponse(second), scholarshipResponse(first));
        when(scholarshipService.summaries(List.of(second, first))).thenReturn(expected);

        List<ScholarshipSummaryResponse> result = shortlistService.list(userId);

        assertThat(result).extracting(ScholarshipSummaryResponse::name)
                .containsExactly("Beta Award", "Alpha Award");
        verify(scholarshipService).summaries(List.of(second, first));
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
    void addingAnUnknownScholarshipReturns404() {
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.of(profile));
        when(scholarshipRepository.existsById(any())).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.add(UUID.randomUUID(), UUID.randomUUID()));
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void addingUsesTheAtomicInsert() {
        UUID userId = UUID.randomUUID();
        UUID scholarshipId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(scholarshipRepository.existsById(scholarshipId)).thenReturn(true);

        shortlistService.add(userId, scholarshipId);

        ArgumentCaptor<UUID> profileId = ArgumentCaptor.forClass(UUID.class);
        verify(shortlistRepository).insertIfMissing(any(), profileId.capture(),
                eq(scholarshipId));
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
    void removingAnUnknownScholarshipReturns404() {
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(any())).thenReturn(Optional.of(profile));
        when(scholarshipRepository.existsById(any())).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> shortlistService.remove(UUID.randomUUID(), UUID.randomUUID()));
        verifyNoInteractions(shortlistRepository);
    }

    @Test
    void removingAShortlistedScholarshipDeletesIt() {
        UUID userId = UUID.randomUUID();
        UUID scholarshipId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        ShortlistedScholarship row =
                new ShortlistedScholarship(profile, scholarship("Alpha"));
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(scholarshipRepository.existsById(scholarshipId)).thenReturn(true);
        when(shortlistRepository.findByProfileIdAndScholarshipId(
                profile.getId(), scholarshipId)).thenReturn(Optional.of(row));

        shortlistService.remove(userId, scholarshipId);

        verify(shortlistRepository).delete(row);
    }

    @Test
    void removingSomethingNotOnTheShortlistIsANoOp() {
        UUID userId = UUID.randomUUID();
        UUID scholarshipId = UUID.randomUUID();
        ApplicantProfile profile = profile();
        when(applicantProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(scholarshipRepository.existsById(scholarshipId)).thenReturn(true);
        when(shortlistRepository.findByProfileIdAndScholarshipId(
                profile.getId(), scholarshipId)).thenReturn(Optional.empty());

        shortlistService.remove(userId, scholarshipId);

        verify(shortlistRepository, never()).delete(any());
    }

    private static ApplicantProfile profile() {
        ApplicantProfile profile = new ApplicantProfile(
                new User("applicant@example.com", "hash", Role.APPLICANT), "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        return profile;
    }

    private static Scholarship scholarship(String name) {
        Scholarship scholarship = new Scholarship(name, "Test Provider", "Canada", null,
                FundingType.FULL, new BigDecimal("20000.00"), "CAD", DegreeLevel.MASTER,
                "Open to international students.", LocalDate.now().plusDays(30), null);
        ReflectionTestUtils.setField(scholarship, "id", UUID.randomUUID());
        return scholarship;
    }

    private static ScholarshipSummaryResponse scholarshipResponse(Scholarship scholarship) {
        return ScholarshipSummaryResponse.from(scholarship, true, false, 30);
    }
}
