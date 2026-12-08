package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The generated plan for one application (F7). There is exactly one timeline
 * per application, and regenerating it replaces the tasks in place.
 */
@Entity
@Table(name = "timelines")
public class Timeline extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    /**
     * Inverse side only; the application owns the task rows. No cascade here so
     * a task is never persisted twice.
     */
    @OneToMany(mappedBy = "timeline", fetch = FetchType.LAZY)
    @OrderBy("dueDate ASC, title ASC")
    private List<Task> tasks = new ArrayList<>();

    protected Timeline() {
        // Required by JPA.
    }

    public Timeline(Application application, LocalDate startDate, LocalDate targetDate) {
        this.application = application;
        this.startDate = startDate;
        this.targetDate = targetDate;
        this.generatedAt = Instant.now();
    }

    public void regenerate(LocalDate startDate, LocalDate targetDate) {
        this.startDate = startDate;
        this.targetDate = targetDate;
        this.generatedAt = Instant.now();
    }

    public void addTask(Task task) {
        task.attachTo(this);
        tasks.add(task);
    }

    public void clearTasks() {
        tasks.clear();
    }

    /** The first unfinished task by due date, if any. */
    public Optional<Task> getNextDueTask() {
        return tasks.stream()
                .filter(task -> task.getStatus() != TaskStatus.DONE)
                .min(Comparator.comparing(Task::getDueDate)
                        .thenComparing(Task::getTitle));
    }

    public Application getApplication() {
        return application;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public List<Task> getTasks() {
        return tasks;
    }
}
