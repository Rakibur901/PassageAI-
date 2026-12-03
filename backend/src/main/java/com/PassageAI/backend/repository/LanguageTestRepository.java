package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.LanguageTest;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LanguageTestRepository extends JpaRepository<LanguageTest, UUID> {
}
