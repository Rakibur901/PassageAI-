package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.ApplicantProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicantProfileRepository extends JpaRepository<ApplicantProfile, UUID> {

    Optional<ApplicantProfile> findByUserId(UUID userId);
}
