package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.OccupationRequest;
import com.PassageAI.backend.dto.ProgramRequest;
import com.PassageAI.backend.dto.ScholarshipRequest;
import com.PassageAI.backend.dto.ScholarshipResponse;
import com.PassageAI.backend.dto.UniversityRequest;
import com.PassageAI.backend.dto.VisaRequirementRequest;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DepartmentRepository;
import com.PassageAI.backend.repository.HospitalRepository;
import com.PassageAI.backend.repository.OccupationRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import com.PassageAI.backend.repository.VerificationRecordRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AdminReferenceServiceTest {

    @Mock
    private UniversityRepository universityRepository;

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private ScholarshipRepository scholarshipRepository;

    @Mock
    private OccupationRepository occupationRepository;

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private VisaRequirementRepository visaRequirementRepository;

    @Mock
    private VerificationRecordRepository verificationRepository;

    @InjectMocks
    private AdminReferenceService adminReferenceService;

    @Test
    void deletingAReferenceRecordRemovesItsVerification() {
        UUID id = UUID.randomUUID();
        Scholarship scholarship = mock(Scholarship.class);
        when(scholarshipRepository.findById(id)).thenReturn(Optional.of(scholarship));

        adminReferenceService.deleteScholarship(id);

        verify(scholarshipRepository).delete(scholarship);
        verify(verificationRepository).deleteByTargetTypeAndTargetId(
                ReferenceDataType.SCHOLARSHIP, id);
    }

    @Test
    void createProgramReturns404WhenUniversityIsMissing() {
        UUID universityId = UUID.randomUUID();
        when(universityRepository.findById(universityId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> adminReferenceService.createProgram(programRequest(universityId)));

        assertThat(exception.getMessage()).isEqualTo("University not found");
        verifyNoInteractions(programRepository);
    }

    @Test
    void getUniversityReturns404WhenItDoesNotExist() {
        UUID universityId = UUID.randomUUID();
        when(universityRepository.findById(universityId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> adminReferenceService.getUniversity(universityId));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("University not found");
    }

    @Test
    void updateUniversityReturns404WhenItDoesNotExist() {
        UUID universityId = UUID.randomUUID();
        when(universityRepository.findById(universityId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminReferenceService.updateUniversity(
                universityId, new UniversityRequest("New name", "UK", "London", null, null, null, true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void occupationRequiresCurrencyWhenSalaryIsSet() {
        OccupationRequest request = new OccupationRequest(
                "Software Engineer", "SOC-15-1252", null, List.of("Java"),
                DegreeLevel.BACHELOR, DemandLevel.HIGH, new BigDecimal("95000.00"), null,
                "United States");

        ApiException exception = assertThrows(ApiException.class,
                () -> adminReferenceService.createOccupation(request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("provided together");
        verifyNoInteractions(occupationRepository);
    }

    @Test
    void visaRequirementRequiresCurrencyWhenFundsAreSet() {
        VisaRequirementRequest request = new VisaRequirementRequest(
                "Canada", "Study Permit", new BigDecimal("20635.00"), null, null, 60,
                false, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> adminReferenceService.createVisaRequirement(request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("provided together");
        verifyNoInteractions(visaRequirementRepository);
    }

    @Test
    void scholarshipWithoutUniversityMapsToNullUniversityFields() {
        when(scholarshipRepository.save(any(Scholarship.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ScholarshipRequest request = new ScholarshipRequest(
                "Chevening Scholarship", "UK Government", "United Kingdom", null,
                FundingType.FULL, new BigDecimal("35000.00"), "GBP", DegreeLevel.MASTER,
                "Citizens of eligible countries.", LocalDate.of(2027, 11, 2),
                "https://www.chevening.org");

        ScholarshipResponse response = adminReferenceService.createScholarship(request);

        assertThat(response.universityId()).isNull();
        assertThat(response.universityName()).isNull();
        assertThat(response.fundingType()).isEqualTo(FundingType.FULL);
    }

    @Test
    void listUniversitiesUsesTheSearchQueryWhenPresent() {
        when(universityRepository.findByNameContainingIgnoreCaseOrCountryContainingIgnoreCase(
                eq("man"), eq("man"), any(Pageable.class))).thenReturn(Page.empty());

        adminReferenceService.listUniversities(0, 10, "  man  ");

        verify(universityRepository)
                .findByNameContainingIgnoreCaseOrCountryContainingIgnoreCase(
                        eq("man"), eq("man"), any(Pageable.class));
    }

    private static ProgramRequest programRequest(UUID universityId) {
        return new ProgramRequest(
                universityId,
                "MSc Advanced Computer Science",
                DegreeLevel.MASTER,
                "Computer Science",
                12,
                new BigDecimal("34000.00"),
                "GBP",
                new BigDecimal("3.20"),
                new BigDecimal("6.5"),
                "September 2027",
                LocalDate.of(2027, 6, 30));
    }
}
