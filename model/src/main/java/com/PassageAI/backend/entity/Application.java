package com.PassageAI.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One university application owned by an applicant profile (F7). It carries the
 * generated timeline and its tasks; status changes and progress belong to F18.
 */
@Entity
@Table(name = "applications")
public class Application extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "university_id", nullable = false)
    private University university;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(name = "target_intake", nullable = false, length = 40)
    private String targetIntake;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "departure_date")
    private LocalDate departureDate;

    @Column(name = "arrival_date")
    private LocalDate arrivalDate;

    @OneToOne(mappedBy = "application", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private Timeline timeline;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("dueDate ASC, title ASC")
    private List<Task> tasks = new ArrayList<>();

    protected Application() {
        // Required by JPA.
    }

    public Application(ApplicantProfile profile, University university, Program program,
                       String targetIntake) {
        this.profile = profile;
        this.university = university;
        this.program = program;
        this.targetIntake = targetIntake;
        this.status = ApplicationStatus.DRAFT;
    }

    /** Records the first submission time; later status changes do not move it. */
    public void changeStatus(ApplicationStatus status) {
        this.status = status;
        if (status == ApplicationStatus.SUBMITTED && submittedAt == null) {
            this.submittedAt = Instant.now();
        }
    }

    /** Percentage of timeline tasks marked done, rounded down. */
    public int calculateProgress() {
        return percentDone(getTimelineTasks());
    }

    /** Percentage of the given tasks marked done, rounded down. */
    public static int percentDone(List<Task> tasks) {
        if (tasks.isEmpty()) {
            return 0;
        }
        long done = tasks.stream()
                .filter(task -> task.getStatus() == TaskStatus.DONE)
                .count();
        return (int) (done * 100 / tasks.size());
    }

    public Optional<Task> getNextDueTask() {
        if (timeline != null) {
            return timeline.getNextDueTask();
        }
        return getTimelineTasks().stream()
                .filter(task -> task.getStatus() != TaskStatus.DONE)
                .min((left, right) -> left.getDueDate().compareTo(right.getDueDate()));
    }

    public void setTimeline(Timeline timeline) {
        this.timeline = timeline;
    }

    public void addTask(Task task) {
        task.attachTo(this);
        tasks.add(task);
    }

    /** Removes the generated timeline tasks and keeps the travel plans. */
    public void clearTimelineTasks() {
        tasks.removeIf(task -> !task.getCategory().isTravel());
    }

    public void planDeparture(LocalDate departureDate) {
        this.departureDate = departureDate;
    }

    public void planArrival(LocalDate arrivalDate) {
        this.arrivalDate = arrivalDate;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public University getUniversity() {
        return university;
    }

    public Program getProgram() {
        return program;
    }

    public String getTargetIntake() {
        return targetIntake;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Timeline getTimeline() {
        return timeline;
    }

    /** Every task, travel plans included. */
    public List<Task> getTasks() {
        return tasks;
    }

    /** The tasks of the application timeline, without the travel plans. */
    public List<Task> getTimelineTasks() {
        return tasks.stream().filter(task -> !task.getCategory().isTravel()).toList();
    }

    public List<Task> getTasksIn(TaskCategory category) {
        return tasks.stream().filter(task -> task.getCategory() == category).toList();
    }

    public LocalDate getDepartureDate() {
        return departureDate;
    }

    public LocalDate getArrivalDate() {
        return arrivalDate;
    }

    /** Kept for the response mapper: the target date of the generated plan. */
    public LocalDate getTargetDate() {
        return timeline == null ? null : timeline.getTargetDate();
    }
}
