package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Task;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByApplicationIdOrderByDueDateAscTitleAsc(UUID applicationId);
}
