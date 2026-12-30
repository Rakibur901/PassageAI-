package com.PassageAI.backend.service;

import com.PassageAI.backend.exception.ApiException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Simple in-memory per-user daily quota for AI endpoints (F11, F15) so a single
 * account cannot exhaust free-tier LLM provider limits.
 */
@Service
public class AiQuotaService {

    public enum Feature {
        DOCUMENT_GENERATION,
        INTERVIEW_TURN
    }

    private final int dailyDocumentLimit;
    private final int dailyInterviewTurnLimit;
    private final Clock clock;
    private final ConcurrentHashMap<QuotaKey, AtomicInteger> counters = new ConcurrentHashMap<>();

    @Autowired
    public AiQuotaService(
            @Value("${app.ai.daily-document-limit:10}") int dailyDocumentLimit,
            @Value("${app.ai.daily-interview-turn-limit:30}") int dailyInterviewTurnLimit,
            Clock clock) {
        this.dailyDocumentLimit = dailyDocumentLimit;
        this.dailyInterviewTurnLimit = dailyInterviewTurnLimit;
        this.clock = clock;
    }

    /** Creates an unlimited quota guard for unit tests that focus on domain rules. */
    public static AiQuotaService unlimited(Clock clock) {
        return new AiQuotaService(Integer.MAX_VALUE, Integer.MAX_VALUE, clock);
    }

    /**
     * Checks and consumes one unit of the caller's daily AI quota.
     * Throws HTTP 429 when the daily limit is reached.
     */
    public void consume(UUID userId, Feature feature) {
        int limit = feature == Feature.DOCUMENT_GENERATION
                ? dailyDocumentLimit
                : dailyInterviewTurnLimit;
        if (limit <= 0) {
            return;
        }

        LocalDate today = LocalDate.now(clock);
        if (counters.size() > 10_000) {
            counters.keySet().removeIf(key -> key.day().isBefore(today));
        }

        QuotaKey key = new QuotaKey(userId, feature, today);
        AtomicInteger used = counters.computeIfAbsent(key, ignored -> new AtomicInteger(0));
        int current = used.incrementAndGet();
        if (current > limit) {
            used.decrementAndGet();
            String label = feature == Feature.DOCUMENT_GENERATION
                    ? "AI document generations"
                    : "AI mock interview turns";
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Daily limit reached (" + limit + " " + label
                            + " per day). Please try again tomorrow.");
        }
    }

    private record QuotaKey(UUID userId, Feature feature, LocalDate day) {}
}
