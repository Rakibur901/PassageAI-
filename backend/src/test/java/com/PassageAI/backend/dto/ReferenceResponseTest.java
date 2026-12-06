package com.PassageAI.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.Department;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Hospital;
import com.PassageAI.backend.entity.Occupation;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.VisaRequirement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReferenceResponseTest {

    @Test
    void programResponseCarriesTheUniversitySummary() {
        University university = university();
        Program program = new Program(university, "MSc Advanced Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12, new BigDecimal("34000.00"), "GBP",
                new BigDecimal("3.20"), new BigDecimal("6.5"), "September 2027",
                LocalDate.of(2027, 6, 30));

        ProgramResponse response = ProgramResponse.from(program);

        assertThat(response.universityId()).isEqualTo(university.getId());
        assertThat(response.universityName()).isEqualTo("University of Manchester");
        assertThat(response.degreeLevel()).isEqualTo(DegreeLevel.MASTER);
        assertThat(response.applicationDeadline()).isEqualTo(LocalDate.of(2027, 6, 30));
    }

    @Test
    void scholarshipResponseAllowsANullUniversity() {
        Scholarship scholarship = new Scholarship("Chevening Scholarship", "UK Government",
                "United Kingdom", null, FundingType.FULL, new BigDecimal("35000.00"), "GBP",
                DegreeLevel.MASTER, "Citizens of eligible countries.",
                LocalDate.of(2027, 11, 2), "https://www.chevening.org");

        ScholarshipResponse response = ScholarshipResponse.from(scholarship);

        assertThat(response.universityId()).isNull();
        assertThat(response.universityName()).isNull();
        assertThat(response.fundingType()).isEqualTo(FundingType.FULL);
    }

    @Test
    void occupationResponseCopiesRequiredSkills() {
        Occupation occupation = new Occupation("Data Scientist", "SOC-15-2051",
                "Turns data into insights.", List.of("Python", "SQL", "Machine Learning"),
                DegreeLevel.MASTER, DemandLevel.HIGH, new BigDecimal("105000.00"), "USD",
                "United States");

        OccupationResponse response = OccupationResponse.from(occupation);

        assertThat(response.requiredSkills())
                .containsExactly("Python", "SQL", "Machine Learning");
        assertThat(response.demandLevel()).isEqualTo(DemandLevel.HIGH);
    }

    @Test
    void visaRequirementResponseCopiesRequiredDocuments() {
        VisaRequirement visaRequirement = new VisaRequirement("Canada", "Study Permit",
                new BigDecimal("20635.00"), "CAD",
                Set.of(DocumentType.PASSPORT, DocumentType.BANK_STATEMENT), 60, false,
                "Attestation letter required.");

        VisaRequirementResponse response = VisaRequirementResponse.from(visaRequirement);

        assertThat(response.requiredDocuments())
                .containsExactlyInAnyOrder(DocumentType.PASSPORT, DocumentType.BANK_STATEMENT);
        assertThat(response.interviewRequired()).isFalse();
    }

    @Test
    void departmentResponseCarriesTheHospitalSummary() {
        Hospital hospital = new Hospital("Mayo Clinic", "United States", "Rochester",
                "200 First Street SW", "https://www.mayoclinic.org");
        Department department = new Department(hospital, "Cardiology",
                "Heart and vascular care.", "Interventional cardiology");
        hospital.addDepartment(department);

        DepartmentResponse response = DepartmentResponse.from(department);

        assertThat(response.hospitalId()).isEqualTo(hospital.getId());
        assertThat(response.hospitalName()).isEqualTo("Mayo Clinic");
        assertThat(response.name()).isEqualTo("Cardiology");
    }

    private static University university() {
        return new University("University of Manchester", "United Kingdom", "Manchester",
                "https://www.manchester.ac.uk", 34, "Large research university.", true);
    }
}
