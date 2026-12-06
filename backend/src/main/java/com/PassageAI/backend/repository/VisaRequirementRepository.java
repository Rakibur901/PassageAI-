package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.VisaRequirement;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisaRequirementRepository extends JpaRepository<VisaRequirement, UUID> {

    Page<VisaRequirement> findByCountryContainingIgnoreCaseOrVisaTypeContainingIgnoreCase(
            String country, String visaType, Pageable pageable);
}
