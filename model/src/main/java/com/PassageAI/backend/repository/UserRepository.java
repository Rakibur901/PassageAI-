package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    /** Active users for F22. */
    long countByLastLoginAtGreaterThanEqual(Instant since);

    /** Users who opted in to the weekly email deadline digest. */
    List<User> findByWeeklyDigestEnabledTrue();
}
