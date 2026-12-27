package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One turn in a mock visa interview transcript (F15), ordered by
 * {@code sequence} inside its session.
 */
@Entity
@Table(name = "interview_messages")
public class InterviewMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private InterviewSession session;

    @Column(nullable = false)
    private int sequence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Speaker speaker;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    protected InterviewMessage() {
        // Required by JPA.
    }

    InterviewMessage(InterviewSession session, int sequence, Speaker speaker,
                     String content) {
        this.session = session;
        this.sequence = sequence;
        this.speaker = speaker;
        this.content = content;
    }

    public InterviewSession getSession() {
        return session;
    }

    public int getSequence() {
        return sequence;
    }

    public Speaker getSpeaker() {
        return speaker;
    }

    public String getContent() {
        return content;
    }

    public String getFeedback() {
        return feedback;
    }
}
