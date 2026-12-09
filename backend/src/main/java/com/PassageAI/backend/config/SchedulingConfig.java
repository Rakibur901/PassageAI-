package com.PassageAI.backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables the reminder jobs. Tests and local debugging can switch it off with
 * {@code app.reminders.scheduling-enabled=false} without disabling the service.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.reminders.scheduling-enabled", havingValue = "true",
        matchIfMissing = true)
public class SchedulingConfig {
}
