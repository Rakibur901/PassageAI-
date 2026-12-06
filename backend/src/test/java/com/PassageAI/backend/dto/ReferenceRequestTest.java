package com.PassageAI.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReferenceRequestTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void programRequestTrimsAndUppercasesCurrency() {
        ProgramRequest request = new ProgramRequest(
                UUID.randomUUID(), "  MSc Computer Science  ", DegreeLevel.MASTER,
                " Computer Science ", 12, new BigDecimal("34000.00"), " gbp ",
                new BigDecimal("3.20"), new BigDecimal("6.5"), " September 2027 ", null);

        assertThat(request.name()).isEqualTo("MSc Computer Science");
        assertThat(request.currency()).isEqualTo("GBP");
        assertThat(VALIDATOR.validate(request)).isEmpty();
    }

    @Test
    void universityRequestRejectsABlankName() {
        UniversityRequest request = new UniversityRequest(
                "   ", "United Kingdom", "Manchester", null, null, null, null);

        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    @Test
    void programRequestRejectsANonPositiveDuration() {
        ProgramRequest request = new ProgramRequest(
                UUID.randomUUID(), "MSc", DegreeLevel.MASTER, "Computer Science", 0,
                new BigDecimal("1.00"), "GBP", null, null, null, null);

        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("durationMonths");
    }

    @Test
    void occupationRequestRejectsABlankSkill() {
        OccupationRequest request = new OccupationRequest(
                "Software Engineer", null, null, List.of("Java", "   "),
                DegreeLevel.BACHELOR, DemandLevel.HIGH, null, null, "United States");

        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .anyMatch(path -> path.startsWith("requiredSkills"));
    }

    @Test
    void occupationRequestDefaultsMissingSkillsToAnEmptyList() {
        OccupationRequest request = new OccupationRequest(
                "Software Engineer", null, null, null,
                DegreeLevel.BACHELOR, DemandLevel.HIGH, null, null, "United States");

        assertThat(request.requiredSkills()).isEmpty();
        assertThat(VALIDATOR.validate(request)).isEmpty();
    }
}
