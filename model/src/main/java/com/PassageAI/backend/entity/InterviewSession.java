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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One mock visa interview for an application (F15). A session starts
 * {@code IN_PROGRESS} with the interviewer's first question, alternates
 * through the applicant's answers and interviewer follow-ups, and is closed
 * exactly once with a score and written feedback.
 */
@Entity
@Table(name = "interview_sessions")
public class InterviewSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterviewStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "overall_score")
    private Integer overallScore;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sequence ASC")
    private List<InterviewMessage> messages = new ArrayList<>();

    protected InterviewSession() {
        // Required by JPA.
    }

    public InterviewSession(Application application, Instant startedAt) {
        this.application = application;
        this.status = InterviewStatus.IN_PROGRESS;
        this.startedAt = startedAt;
    }

    /**
     * Appends one message with the next sequence number and attaches it to
     * this session.
     */
    public InterviewMessage addMessage(Speaker speaker, String content) {
        int nextSequence = messages.stream()
                .mapToInt(InterviewMessage::getSequence)
                .max()
                .orElse(-1) + 1;
        InterviewMessage message = new InterviewMessage(
                this, nextSequence, speaker, content);
        messages.add(message);
        return message;
    }

    /** Completes the session with its final score and written feedback. */
    public void finish(int score, String feedback, Instant endedAt) {
        this.status = InterviewStatus.COMPLETED;
        this.overallScore = score;
        this.feedback = feedback;
        this.endedAt = endedAt;
    }

    public boolean isCompleted() {
        return status == InterviewStatus.COMPLETED;
    }

    public Application getApplication() {
        return application;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public Integer getOverallScore() {
        return overallScore;
    }

    public String getFeedback() {
        return feedback;
    }

    public List<InterviewMessage> getMessages() {
        return messages;
    }
}
