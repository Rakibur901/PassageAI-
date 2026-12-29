package com.PassageAI.backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables every scheduled job: reminders (F8), data collection (F23) and
 * expiry of old checks (F24). A single job stops when its cron property is
 * {@code -}. Tests and local debugging can switch it off with
 * {@code app.reminders.scheduling-enabled=false} without disabling the service.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.reminders.scheduling-enabled", havingValue = "true",
        matchIfMissing = true)
public class SchedulingConfig {
}
