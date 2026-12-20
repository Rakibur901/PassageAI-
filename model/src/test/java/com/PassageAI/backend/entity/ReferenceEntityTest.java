package com.PassageAI.backend.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReferenceEntityTest {

    @Test
    void addingProgramKeepsBothSidesOfTheRelationship() {
        University university = university();
        Program program = program(university);

        university.addProgram(program);

        assertThat(university.getPrograms()).containsExactly(program);
        assertThat(program.getUniversity()).isSameAs(university);
    }

    @Test
    void removingProgramDropsItFromTheUniversity() {
        University university = university();
        Program program = program(university);
        university.addProgram(program);

        university.removeProgram(program);

        assertThat(university.getPrograms()).isEmpty();
    }

    @Test
    void addingDepartmentKeepsBothSidesOfTheRelationship() {
        Hospital hospital = hospital();
        Department department = department(hospital);

        hospital.addDepartment(department);

        assertThat(hospital.getDepartments()).containsExactly(department);
        assertThat(department.getHospital()).isSameAs(hospital);
    }

    @Test
    void addingScholarshipKeepsBothSidesOfTheRelationship() {
        University university = university();
        Scholarship scholarship = scholarship(university);

        university.addScholarship(scholarship);

        assertThat(university.getScholarships()).containsExactly(scholarship);
        assertThat(scholarship.getUniversity()).isSameAs(university);
    }

    @Test
    void occupationCopiesSkillsIntoItsOwnList() {
        List<String> skills = new ArrayList<>(List.of("Java", "SQL"));

        Occupation occupation = new Occupation("Software Engineer", "SOC-15-1252",
                "Builds software", skills, DegreeLevel.BACHELOR, DemandLevel.HIGH,
                new BigDecimal("95000.00"), "USD", "United States");

        skills.add("Docker");

        assertThat(occupation.getRequiredSkills()).containsExactly("Java", "SQL");
        assertThat(occupation.getMinQualification()).isEqualTo(DegreeLevel.BACHELOR);
        assertThat(occupation.getDemandLevel()).isEqualTo(DemandLevel.HIGH);
    }

    @Test
    void visaRequirementCopiesDocumentsIntoItsOwnSet() {
        Set<DocumentType> documents = new LinkedHashSet<>(
                List.of(DocumentType.PASSPORT, DocumentType.BANK_STATEMENT));

        VisaRequirement visaRequirement = new VisaRequirement("United Kingdom",
                "Student Visa", new BigDecimal("13347.00"), "GBP", documents, 15, true,
                "Hold funds for 28 days.");

        documents.add(DocumentType.PHOTO);

        assertThat(visaRequirement.getRequiredDocuments())
                .containsExactlyInAnyOrder(DocumentType.PASSPORT, DocumentType.BANK_STATEMENT);
        assertThat(visaRequirement.isInterviewRequired()).isTrue();
        assertThat(visaRequirement.getProcessingTimeDays()).isEqualTo(15);
    }

    @Test
    void updatingOccupationReplacesItsSkills() {
        Occupation occupation = new Occupation("Software Engineer", "SOC-15-1252",
                "Builds software", List.of("Java", "SQL"), DegreeLevel.BACHELOR,
                DemandLevel.HIGH, new BigDecimal("95000.00"), "USD", "United States");

        occupation.updateDetails("Software Engineer", "SOC-15-1252", "Builds software",
                List.of("Kotlin", "AWS"), DegreeLevel.BACHELOR, DemandLevel.HIGH,
                new BigDecimal("98000.00"), "USD", "United States");

        assertThat(occupation.getRequiredSkills()).containsExactly("Kotlin", "AWS");
    }

    static University university() {
        return new University("University of Manchester", "United Kingdom", "Manchester",
                "https://www.manchester.ac.uk", 34, "Large research university.", true);
    }

    static Program program(University university) {
        return new Program(university, "MSc Advanced Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("34000.00"), "GBP",
                new BigDecimal("3.20"), new BigDecimal("6.5"), "September 2027",
                LocalDate.of(2027, 6, 30));
    }

    static Hospital hospital() {
        return new Hospital("Mayo Clinic", "United States", "Rochester",
                "200 First Street SW", "https://www.mayoclinic.org");
    }

    static Department department(Hospital hospital) {
        return new Department(hospital, "Cardiology", "Heart and vascular care.",
                "Interventional cardiology, echocardiography");
    }

    static Scholarship scholarship(University university) {
        return new Scholarship("Chevening Scholarship", "UK Government", "United Kingdom",
                university, FundingType.FULL, new BigDecimal("35000.00"), "GBP",
                DegreeLevel.MASTER, "Citizens of eligible countries.", LocalDate.of(2027, 11, 2),
                "https://www.chevening.org");
    }
}
