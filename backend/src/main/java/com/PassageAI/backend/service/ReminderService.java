package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReminderResponse;
import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ReminderRepository;
import com.PassageAI.backend.repository.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * In-app reminders for upcoming tasks (F8). One job creates pending reminders
 * for unfinished tasks due soon; another marks due reminders sent. Every list
 * and dismiss lookup is scoped to the caller, so another applicant's reminder
 * is a 404.
 */
@Service
public class ReminderService {

    private static final DateTimeFormatter MESSAGE_DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final LocalTime DELIVERY_TIME = LocalTime.of(9, 0);

    private final ReminderRepository reminderRepository;
    private final TaskRepository taskRepository;
    private final Clock clock;
    private final int lookaheadDays;
    private final int leadDays;

    public ReminderService(ReminderRepository reminderRepository,
                           TaskRepository taskRepository,
                           Clock clock,
                           @Value("${app.reminders.lookahead-days:7}") int lookaheadDays,
                           @Value("${app.reminders.lead-days:3}") int leadDays) {
        this.reminderRepository = reminderRepository;
        this.taskRepository = taskRepository;
        this.clock = clock;
        this.lookaheadDays = lookaheadDays;
        this.leadDays = leadDays;
    }

    /**
     * Creates one reminder per unfinished task due within the lookahead window.
     * The timestamp is derived from the due date, so re-running the job cannot
     * duplicate an existing reminder.
     */
    @Scheduled(cron = "${app.reminders.create-cron:0 0 * * * *}")
    @Transactional
    public int createDueReminders() {
        LocalDate dueBy = LocalDate.now(clock).plusDays(lookaheadDays);
        List<Task> tasks = taskRepository.findUnfinishedDueBy(dueBy);
        int created = 0;
        for (Task task : tasks) {
            Instant remindAt = reminderInstant(task.getDueDate());
            if (reminderRepository.existsByTaskIdAndRemindAt(task.getId(), remindAt)) {
                continue;
            }
            Reminder reminder = new Reminder(
                    task.getApplication().getProfile().getUser(),
                    task,
                    messageFor(task),
                    remindAt,
                    ReminderChannel.IN_APP);
            reminderRepository.save(reminder);
            created++;
        }
        return created;
    }

    /** Marks every pending reminder whose time has arrived as sent. */
    @Scheduled(cron = "${app.reminders.dispatch-cron:0 */5 * * * *}")
    @Transactional
    public int dispatchDueReminders() {
        List<Reminder> due = reminderRepository
                .findByStatusAndRemindAtLessThanEqual(ReminderStatus.PENDING,
                        Instant.now(clock));
        due.forEach(Reminder::markSent);
        return due.size();
    }

    @Transactional(readOnly = true)
    public PageResponse<ReminderResponse> list(UUID userId, ReminderStatus status,
                                               int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("remindAt")));
        Page<Reminder> reminders = status == null
                ? reminderRepository.findByUserIdAndStatusNot(userId,
                        ReminderStatus.DISMISSED, pageable)
                : reminderRepository.findByUserIdAndStatus(userId, status, pageable);
        return PageResponse.from(reminders.map(ReminderResponse::from));
    }

    @Transactional
    public void dismiss(UUID userId, UUID reminderId) {
        Reminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        reminder.dismiss();
    }

    private Instant reminderInstant(LocalDate dueDate) {
        return dueDate.minusDays(leadDays).atTime(DELIVERY_TIME).atZone(ZoneOffset.UTC)
                .toInstant();
    }

    private static String messageFor(Task task) {
        return "\"%s\" is due on %s".formatted(task.getTitle(),
                task.getDueDate().format(MESSAGE_DATE));
    }
}
