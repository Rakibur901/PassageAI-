package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderRepository extends JpaRepository<Reminder, UUID> {

    /** Default list: everything except dismissed reminders. */
    @EntityGraph(attributePaths = {"task", "appointment"})
    Page<Reminder> findByUserIdAndStatusNot(UUID userId, ReminderStatus status,
                                            Pageable pageable);

    @EntityGraph(attributePaths = {"task", "appointment"})
    Page<Reminder> findByUserIdAndStatus(UUID userId, ReminderStatus status,
                                         Pageable pageable);

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    Optional<Reminder> findByIdAndUserId(UUID id, UUID userId);

    List<Reminder> findByStatusAndRemindAtLessThanEqual(ReminderStatus status,
                                                        Instant remindAt);

    /** Guards the scheduled creator against duplicates after a restart. */
    boolean existsByTaskIdAndRemindAt(UUID taskId, Instant remindAt);

    /** One appointment reminder per appointment (F17), newest first. */
    Optional<Reminder> findFirstByAppointmentIdOrderByCreatedAtDesc(UUID appointmentId);

    /** Drops reminders that carry an old due date after a travel plan moved (F19, F20). */
    void deleteByTaskIdIn(Collection<UUID> taskIds);
}
