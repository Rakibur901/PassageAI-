package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.VisaRequirement;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisaRequirementRepository extends JpaRepository<VisaRequirement, UUID> {

    Page<VisaRequirement> findByCountryContainingIgnoreCaseOrVisaTypeContainingIgnoreCase(
            String country, String visaType, Pageable pageable);

    /**
     * The requirement for a destination country (F10). There is one row per
     * country and visa type; the first is enough for the document checklist.
     */
    Optional<VisaRequirement> findFirstByCountryIgnoreCase(String country);

    /** Matches a collected record to the live one by its natural key (F23). */
    Optional<VisaRequirement> findFirstByCountryIgnoreCaseAndVisaTypeIgnoreCase(
            String country, String visaType);
}
