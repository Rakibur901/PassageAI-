package com.PassageAI.backend.service;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.Timeline;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Builds the rule-based application checklist (F7). Every task is placed a set
 * number of days before the program deadline, and dates that would already be
 * in the past are clamped to today so the plan stays actionable.
 */
@Service
public class TimelineService {

    /** Used when a program has no published application deadline. */
    public static final int DEFAULT_HORIZON_DAYS = 90;

    private static final List<TaskSpec> TASKS = List.of(
            new TaskSpec(150, TaskCategory.DOCUMENT,
                    "Check your passport validity",
                    "Make sure your passport stays valid for at least six months after your planned arrival.",
                    Priority.HIGH),
            new TaskSpec(120, TaskCategory.OTHER,
                    "Book and take your English language test",
                    "Register for IELTS, TOEFL, PTE or Duolingo early enough for the result to arrive before the deadline.",
                    Priority.HIGH),
            new TaskSpec(100, TaskCategory.FINANCIAL,
                    "Review scholarship and funding deadlines",
                    "Shortlist scholarships and note their separate deadlines and required documents.",
                    Priority.MEDIUM),
            new TaskSpec(90, TaskCategory.DOCUMENT,
                    "Request recommendation letters",
                    "Ask two referees and give them your CV, transcript and a summary of your goals.",
                    Priority.HIGH),
            new TaskSpec(90, TaskCategory.DOCUMENT,
                    "Prepare your academic transcripts",
                    "Request official transcripts and, if needed, certified translations.",
                    Priority.HIGH),
            new TaskSpec(60, TaskCategory.DOCUMENT,
                    "Write your statement of purpose",
                    "Explain your goals, the program fit and why you chose this university.",
                    Priority.HIGH),
            new TaskSpec(60, TaskCategory.DOCUMENT,
                    "Update your CV",
                    "Keep it to one or two pages and highlight relevant projects and experience.",
                    Priority.MEDIUM),
            new TaskSpec(45, TaskCategory.FINANCIAL,
                    "Prepare proof of funds",
                    "Collect bank statements or a sponsor letter covering tuition and living costs.",
                    Priority.HIGH),
            new TaskSpec(30, TaskCategory.APPLICATION,
                    "Complete the university application form",
                    "Fill in every section and upload the required documents to the portal.",
                    Priority.HIGH),
            new TaskSpec(21, TaskCategory.APPLICATION,
                    "Pay the application fee",
                    "Check the accepted payment methods and keep the receipt.",
                    Priority.MEDIUM),
            new TaskSpec(14, TaskCategory.APPLICATION,
                    "Submit your application",
                    "Review everything once more, then submit before the deadline and save the confirmation.",
                    Priority.HIGH),
            new TaskSpec(7, TaskCategory.APPLICATION,
                    "Confirm submission and track your portal",
                    "Check that the university received every document and watch for follow-up emails.",
                    Priority.MEDIUM));

    public static final int GENERATED_TASK_COUNT = TASKS.size();

    /**
     * Generates (or regenerates) the timeline on an application. Call inside a
     * transaction and persist the application afterwards: it cascades the new
     * timeline and tasks.
     */
    public void generate(Application application) {
        LocalDate today = LocalDate.now();
        LocalDate targetDate = application.getProgram().getApplicationDeadline();
        if (targetDate == null) {
            targetDate = today.plusDays(DEFAULT_HORIZON_DAYS);
        }

        Timeline timeline = application.getTimeline();
        if (timeline == null) {
            timeline = new Timeline(application, today, targetDate);
            application.setTimeline(timeline);
        } else {
            timeline.regenerate(today, targetDate);
        }

        application.clearTimelineTasks();
        timeline.clearTasks();

        for (TaskSpec spec : TASKS) {
            LocalDate dueDate = targetDate.minusDays(spec.daysBeforeDeadline());
            if (dueDate.isBefore(today)) {
                dueDate = today;
            }
            Task task = new Task(application, spec.category(), spec.title(),
                    spec.description(), dueDate, spec.priority());
            application.addTask(task);
            timeline.addTask(task);
        }
    }

    private record TaskSpec(int daysBeforeDeadline, TaskCategory category, String title,
                            String description, Priority priority) {
    }
}
