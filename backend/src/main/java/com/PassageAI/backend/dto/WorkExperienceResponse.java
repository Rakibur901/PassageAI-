package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.WorkExperience;
import java.time.LocalDate;
import java.util.UUID;

public record WorkExperienceResponse(
        UUID id,
        String employer,
        String jobTitle,
        LocalDate startDate,
        LocalDate endDate,
        boolean current,
        String description) {

    public static WorkExperienceResponse from(WorkExperience workExperience) {
        return new WorkExperienceResponse(
                workExperience.getId(),
                workExperience.getEmployer(),
                workExperience.getJobTitle(),
                workExperience.getStartDate(),
                workExperience.getEndDate(),
                workExperience.isCurrent(),
                workExperience.getDescription());
    }
}
