package com.PassageAI.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.PassageAI.backend.exception.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AiQuotaServiceTest {

    @Test
    void enforcesDailyDocumentLimitPerUserAndResetsNextDay() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-30T10:00:00Z"));
        AiQuotaService quota = new AiQuotaService(2, 5, clock);
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();

        assertDoesNotThrow(() -> quota.consume(userA, AiQuotaService.Feature.DOCUMENT_GENERATION));
        assertDoesNotThrow(() -> quota.consume(userA, AiQuotaService.Feature.DOCUMENT_GENERATION));

        ApiException limited = assertThrows(ApiException.class,
                () -> quota.consume(userA, AiQuotaService.Feature.DOCUMENT_GENERATION));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, limited.getStatus());

        // Another user still has their full daily allowance.
        assertDoesNotThrow(() -> quota.consume(userB, AiQuotaService.Feature.DOCUMENT_GENERATION));

        // Next UTC day resets user A's counter.
        clock.setInstant(Instant.parse("2026-12-31T00:05:00Z"));
        assertDoesNotThrow(() -> quota.consume(userA, AiQuotaService.Feature.DOCUMENT_GENERATION));
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
