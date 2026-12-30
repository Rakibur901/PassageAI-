package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.DigestPreferenceResponse;
import com.PassageAI.backend.dto.DigestSendResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.ShortlistedScholarship;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ShortlistedScholarshipRepository;
import com.PassageAI.backend.repository.TaskRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opt-in weekly email deadline digest delivered via {@link EmailService} (Brevo/Resend free tier).
 *
 * <p>Summarizes upcoming/overdue unfinished application tasks (next 14 days) and
 * shortlisted scholarships closing within 30 days. Scheduled weekly on Mondays at 09:00 UTC,
 * and also triggerable on demand by the signed-in applicant with a short cooldown.</p>
 */
@Service
public class DeadlineDigestService {

    private static final Logger log = LoggerFactory.getLogger(DeadlineDigestService.class);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final int TASK_LOOKAHEAD_DAYS = 14;
    private static final int SCHOLARSHIP_LOOKAHEAD_DAYS = 30;
    private static final Duration SCHEDULED_DEDUP_WINDOW = Duration.ofDays(6);
    private static final Duration MANUAL_COOLDOWN = Duration.ofMinutes(2);

    private final UserRepository userRepository;
    private final ApplicantProfileRepository profileRepository;
    private final TaskRepository taskRepository;
    private final ShortlistedScholarshipRepository shortlistRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final String frontendBaseUrl;
    private final ConcurrentHashMap<UUID, Instant> lastManualSendByUser = new ConcurrentHashMap<>();

    @Autowired
    public DeadlineDigestService(
            UserRepository userRepository,
            ApplicantProfileRepository profileRepository,
            TaskRepository taskRepository,
            ShortlistedScholarshipRepository shortlistRepository,
            EmailService emailService,
            Clock clock,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.taskRepository = taskRepository;
        this.shortlistRepository = shortlistRepository;
        this.emailService = emailService;
        this.clock = clock;
        this.frontendBaseUrl = frontendBaseUrl == null || frontendBaseUrl.isBlank()
                ? "http://localhost:5173"
                : frontendBaseUrl.trim().replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public DigestPreferenceResponse getPreference(UUID userId) {
        User user = requireUser(userId);
        return new DigestPreferenceResponse(
                user.isWeeklyDigestEnabled(),
                user.getLastDigestSentAt(),
                emailService.isConfigured());
    }

    @Transactional
    public DigestPreferenceResponse updatePreference(UUID userId, boolean enabled) {
        User user = requireUser(userId);
        user.setWeeklyDigestEnabled(enabled);
        userRepository.save(user);
        return new DigestPreferenceResponse(
                user.isWeeklyDigestEnabled(),
                user.getLastDigestSentAt(),
                emailService.isConfigured());
    }

    /** Sends the caller's deadline digest right away (with a 2-minute anti-spam cooldown). */
    @Transactional
    public DigestSendResponse sendNow(UUID userId) {
        User user = requireUser(userId);
        Instant now = Instant.now(clock);

        Instant previousManual = lastManualSendByUser.get(userId);
        if (previousManual != null && now.isBefore(previousManual.plus(MANUAL_COOLDOWN))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait a couple of minutes before sending another digest email.");
        }

        DigestPayload payload = buildPayload(userId, LocalDate.now(clock));
        sendEmail(user, payload, now);
        lastManualSendByUser.put(userId, now);

        boolean configured = emailService.isConfigured();
        String message = configured
                ? "Digest email sent to %s (%d task%s, %d closing scholarship%s)."
                        .formatted(
                                user.getEmail(),
                                payload.tasks().size(),
                                payload.tasks().size() == 1 ? "" : "s",
                                payload.scholarships().size(),
                                payload.scholarships().size() == 1 ? "" : "s")
                : "Email provider is not configured in this environment. Digest preview was logged on the server.";

        return new DigestSendResponse(
                payload.tasks().size(),
                payload.scholarships().size(),
                now,
                configured,
                message);
    }

    /**
     * Weekly scheduled run (Mondays at 09:00 UTC). Skips users sent a digest in the last
     * 6 days and users with nothing upcoming to conserve free email quota.
     */
    @Scheduled(cron = "${app.digest.cron:0 0 9 * * MON}", zone = "UTC")
    @Transactional
    public int sendWeeklyDigests() {
        Instant now = Instant.now(clock);
        LocalDate today = LocalDate.now(clock);
        List<User> optedIn = userRepository.findByWeeklyDigestEnabledTrue();
        int sent = 0;

        for (User user : optedIn) {
            Instant lastSent = user.getLastDigestSentAt();
            if (lastSent != null && now.isBefore(lastSent.plus(SCHEDULED_DEDUP_WINDOW))) {
                continue;
            }
            DigestPayload payload = buildPayload(user.getId(), today);
            if (payload.isEmpty()) {
                continue;
            }
            try {
                sendEmail(user, payload, now);
                sent++;
            } catch (RuntimeException exception) {
                log.warn("Weekly digest failed for user {}: {}", user.getId(), exception.getMessage());
            }
        }
        return sent;
    }

    private void sendEmail(User user, DigestPayload payload, Instant now) {
        String subject = payload.isEmpty()
                ? "Your Passage AI weekly check-in: all caught up"
                : "Passage AI weekly digest: %d upcoming deadline%s"
                        .formatted(payload.totalItems(), payload.totalItems() == 1 ? "" : "s");

        emailService.sendDeadlineDigest(user.getEmail(), subject, payload.textBody(), payload.htmlBody());
        user.recordDigestSent(now);
        userRepository.save(user);
    }

    DigestPayload buildPayload(UUID userId, LocalDate today) {
        LocalDate taskDueBy = today.plusDays(TASK_LOOKAHEAD_DAYS);
        List<Task> tasks = taskRepository.findUpcomingByUserId(userId, taskDueBy);

        LocalDate scholarshipDueBy = today.plusDays(SCHOLARSHIP_LOOKAHEAD_DAYS);
        Optional<ApplicantProfile> profile = profileRepository.findByUserId(userId);
        List<Scholarship> closingScholarships = profile
                .map(p -> shortlistRepository.findByProfileIdOrderByCreatedAtDesc(p.getId()).stream()
                        .map(ShortlistedScholarship::getScholarship)
                        .filter(s -> s.getDeadline() != null
                                && !s.getDeadline().isBefore(today)
                                && !s.getDeadline().isAfter(scholarshipDueBy))
                        .sorted(Comparator.comparing(Scholarship::getDeadline)
                                .thenComparing(Scholarship::getName))
                        .toList())
                .orElse(List.of());

        String text = renderText(tasks, closingScholarships, today);
        String html = renderHtml(tasks, closingScholarships, today);
        return new DigestPayload(tasks, closingScholarships, text, html);
    }

    private String renderText(List<Task> tasks, List<Scholarship> scholarships, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hi,\n\nHere is your Passage AI deadline summary as of ")
                .append(today.format(DATE_FORMAT)).append(":\n\n");

        if (tasks.isEmpty() && scholarships.isEmpty()) {
            sb.append("You have no unfinished tasks due in the next ")
                    .append(TASK_LOOKAHEAD_DAYS)
                    .append(" days and no shortlisted scholarships closing in the next ")
                    .append(SCHOLARSHIP_LOOKAHEAD_DAYS).append(" days.\n\n");
        }

        if (!tasks.isEmpty()) {
            sb.append("UPCOMING & OVERDUE TASKS\n");
            for (Task task : tasks) {
                long days = ChronoUnit.DAYS.between(today, task.getDueDate());
                String timing = days < 0
                        ? Math.abs(days) + "d overdue"
                        : days == 0 ? "due today" : "in " + days + "d";
                sb.append("- ").append(task.getTitle())
                        .append(" (").append(task.getApplication().getUniversity().getName()).append(") — ")
                        .append(task.getDueDate().format(DATE_FORMAT))
                        .append(" [").append(timing).append("]\n");
            }
            sb.append("\n");
        }

        if (!scholarships.isEmpty()) {
            sb.append("CLOSING SHORTLISTED SCHOLARSHIPS\n");
            for (Scholarship s : scholarships) {
                long days = ChronoUnit.DAYS.between(today, s.getDeadline());
                sb.append("- ").append(s.getName())
                        .append(" (").append(s.getCountry()).append(") — ")
                        .append(s.getDeadline().format(DATE_FORMAT))
                        .append(" [").append(days == 0 ? "closes today" : days + "d left").append("]\n");
            }
            sb.append("\n");
        }

        sb.append("Open your workspace: ").append(frontendBaseUrl).append("/tracking\n")
                .append("Manage email digest settings: ").append(frontendBaseUrl).append("/reminders\n");
        return sb.toString();
    }

    private String renderHtml(List<Task> tasks, List<Scholarship> scholarships, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"font-family:system-ui,-apple-system,sans-serif;max-width:560px;margin:0 auto;color:#1e293b;line-height:1.5;\">")
                .append("<p style=\"font-size:12px;font-weight:700;letter-spacing:0.06em;text-transform:uppercase;color:#4f46e5;margin:0 0 6px;\">Passage AI · Weekly Digest</p>")
                .append("<h2 style=\"margin:0 0 12px;font-size:22px;color:#0f172a;\">Your upcoming deadlines</h2>")
                .append("<p style=\"margin:0 0 20px;font-size:14px;color:#475569;\">Summary as of ")
                .append(escapeHtml(today.format(DATE_FORMAT))).append(".</p>");

        if (tasks.isEmpty() && scholarships.isEmpty()) {
            sb.append("<div style=\"padding:16px;border-radius:10px;background:#f8fafc;border:1px solid #e2e8f0;margin-bottom:20px;\">")
                    .append("<p style=\"margin:0;font-size:14px;color:#334155;\">You are all caught up — no tasks due in the next ")
                    .append(TASK_LOOKAHEAD_DAYS)
                    .append(" days and no shortlisted scholarships closing in the next ")
                    .append(SCHOLARSHIP_LOOKAHEAD_DAYS).append(" days.</p></div>");
        }

        if (!tasks.isEmpty()) {
            sb.append("<h3 style=\"font-size:14px;text-transform:uppercase;letter-spacing:0.04em;color:#334155;margin:0 0 8px;\">Tasks due soon</h3>")
                    .append("<ul style=\"padding-left:18px;margin:0 0 20px;\">");
            for (Task task : tasks) {
                long days = ChronoUnit.DAYS.between(today, task.getDueDate());
                String timing = days < 0
                        ? Math.abs(days) + "d overdue"
                        : days == 0 ? "due today" : "in " + days + "d";
                String color = days < 0 ? "#dc2626" : "#4f46e5";
                sb.append("<li style=\"margin-bottom:8px;font-size:14px;\"><strong>")
                        .append(escapeHtml(task.getTitle()))
                        .append("</strong> <span style=\"color:#64748b;\">(")
                        .append(escapeHtml(task.getApplication().getUniversity().getName()))
                        .append(")</span> — ")
                        .append(escapeHtml(task.getDueDate().format(DATE_FORMAT)))
                        .append(" <span style=\"color:").append(color).append(";font-weight:600;\">")
                        .append(escapeHtml(timing)).append("</span></li>");
            }
            sb.append("</ul>");
        }

        if (!scholarships.isEmpty()) {
            sb.append("<h3 style=\"font-size:14px;text-transform:uppercase;letter-spacing:0.04em;color:#334155;margin:0 0 8px;\">Shortlisted scholarships closing soon</h3>")
                    .append("<ul style=\"padding-left:18px;margin:0 0 20px;\">");
            for (Scholarship s : scholarships) {
                long days = ChronoUnit.DAYS.between(today, s.getDeadline());
                String timing = days == 0 ? "closes today" : days + "d left";
                sb.append("<li style=\"margin-bottom:8px;font-size:14px;\"><strong>")
                        .append(escapeHtml(s.getName()))
                        .append("</strong> <span style=\"color:#64748b;\">(")
                        .append(escapeHtml(s.getCountry()))
                        .append(")</span> — ")
                        .append(escapeHtml(s.getDeadline().format(DATE_FORMAT)))
                        .append(" <span style=\"color:#b45309;font-weight:600;\">")
                        .append(escapeHtml(timing)).append("</span></li>");
            }
            sb.append("</ul>");
        }

        sb.append("<p style=\"margin:24px 0 18px;\">")
                .append("<a href=\"").append(escapeHtml(frontendBaseUrl)).append("/tracking\" ")
                .append("style=\"display:inline-block;background:#4f46e5;color:#ffffff;text-decoration:none;padding:11px 18px;border-radius:8px;font-weight:600;font-size:14px;\">")
                .append("Open my applications</a></p>")
                .append("<p style=\"font-size:12px;color:#64748b;border-top:1px solid #e2e8f0;padding-top:12px;\">")
                .append("You received this email because weekly digests are turned on in your ")
                .append("<a href=\"").append(escapeHtml(frontendBaseUrl)).append("/reminders\" style=\"color:#4f46e5;\">Passage AI reminder settings</a>.</p>")
                .append("</div>");
        return sb.toString();
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    record DigestPayload(
            List<Task> tasks,
            List<Scholarship> scholarships,
            String textBody,
            String htmlBody) {

        int totalItems() {
            return tasks.size() + scholarships.size();
        }

        boolean isEmpty() {
            return tasks.isEmpty() && scholarships.isEmpty();
        }
    }
}
