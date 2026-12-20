package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.entity.Timeline;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class TimelineServiceTest {

    private final TimelineService timelineService = new TimelineService();

    @Test
    void generateBuildsTheFullChecklistFromTheDeadline() {
        LocalDate deadline = LocalDate.now().plusDays(200);
        Application application = application(deadline);

        timelineService.generate(application);

        assertThat(application.getTasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
        assertThat(task(application, "Submit your application").getDueDate())
                .isEqualTo(deadline.minusDays(14));
        assertThat(task(application, "Check your passport validity").getDueDate())
                .isEqualTo(deadline.minusDays(150));
        assertThat(application.getTimeline().getStartDate()).isEqualTo(LocalDate.now());
        assertThat(application.getTimeline().getTargetDate()).isEqualTo(deadline);
        assertThat(application.getTimeline().getGeneratedAt()).isNotNull();
    }

    @Test
    void generateClampsDueDatesThatWouldBeInThePast() {
        Application application = application(LocalDate.now().plusDays(10));

        timelineService.generate(application);

        assertThat(application.getTasks())
                .allSatisfy(task -> assertThat(task.getDueDate())
                        .isAfterOrEqualTo(LocalDate.now()));
        assertThat(task(application, "Submit your application").getDueDate())
                .isEqualTo(LocalDate.now());
    }

    @Test
    void generateFallsBackToNinetyDaysWhenThereIsNoDeadline() {
        Application application = application(null);

        timelineService.generate(application);

        assertThat(application.getTimeline().getTargetDate())
                .isEqualTo(LocalDate.now().plusDays(TimelineService.DEFAULT_HORIZON_DAYS));
        assertThat(task(application, "Confirm submission and track your portal").getDueDate())
                .isEqualTo(LocalDate.now().plusDays(TimelineService.DEFAULT_HORIZON_DAYS - 7));
    }

    @Test
    void generateAssignsSensibleCategoriesAndPriorities() {
        Application application = application(LocalDate.now().plusDays(200));

        timelineService.generate(application);

        Task passport = task(application, "Check your passport validity");
        assertThat(passport.getCategory()).isEqualTo(TaskCategory.DOCUMENT);
        assertThat(passport.getPriority()).isEqualTo(Priority.HIGH);

        Task languageTest = task(application, "Book and take your English language test");
        assertThat(languageTest.getCategory()).isEqualTo(TaskCategory.OTHER);
        assertThat(languageTest.getPriority()).isEqualTo(Priority.HIGH);

        Task submit = task(application, "Submit your application");
        assertThat(submit.getCategory()).isEqualTo(TaskCategory.APPLICATION);
        assertThat(submit.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void generateOrdersTasksAndFindsTheNextDueTask() {
        Application application = application(LocalDate.now().plusDays(200));

        timelineService.generate(application);

        assertThat(application.getTasks())
                .extracting(Task::getDueDate)
                .isSorted();
        assertThat(application.getTimeline().getNextDueTask())
                .isPresent()
                .get()
                .extracting(Task::getTitle)
                .isEqualTo("Check your passport validity");

        application.getTimeline().getNextDueTask().orElseThrow().markDone();

        assertThat(application.getTimeline().getNextDueTask())
                .isPresent()
                .get()
                .extracting(Task::getTitle)
                .isEqualTo("Book and take your English language test");
    }

    @Test
    void progressCountsCompletedTasks() {
        Application application = application(LocalDate.now().plusDays(200));
        timelineService.generate(application);

        application.getTasks().stream().limit(3).forEach(Task::markDone);

        assertThat(application.calculateProgress()).isEqualTo(25);
    }

    @Test
    void regenerateReplacesTasksInsteadOfDuplicatingThem() {
        Application application = application(LocalDate.now().plusDays(200));
        timelineService.generate(application);
        Timeline timeline = application.getTimeline();
        int taskCount = application.getTasks().size();

        application.getProgram().updateDetails("MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP",
                null, null, "Fall 2027", LocalDate.now().plusDays(300));
        timelineService.generate(application);

        assertThat(application.getTimeline()).isSameAs(timeline);
        assertThat(application.getTasks()).hasSize(taskCount);
        assertThat(application.getTimeline().getTargetDate())
                .isEqualTo(LocalDate.now().plusDays(300));
        assertThat(task(application, "Submit your application").getDueDate())
                .isEqualTo(LocalDate.now().plusDays(286));
        assertThat(application.getTasks())
                .allSatisfy(task -> assertThat(task.getTimeline()).isSameAs(timeline));
    }

    @Test
    void aPastDeadlineTaskIsOverdueAndDoneClearsIt() {
        Application application = application(LocalDate.now().plusDays(200));
        timelineService.generate(application);
        Task submit = task(application, "Submit your application");

        // Generated due dates are clamped, so make it overdue directly for the check.
        ReflectionTestUtils.setField(submit, "dueDate", LocalDate.now().minusDays(1));
        assertThat(submit.isOverdue()).isTrue();

        submit.markDone();

        assertThat(submit.isOverdue()).isFalse();
        assertThat(submit.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(submit.getCompletedAt()).isNotNull();
    }

    private static Task task(Application application, String title) {
        return application.getTasks().stream()
                .filter(task -> task.getTitle().equals(title))
                .findFirst()
                .orElseThrow();
    }

    private static Application application(LocalDate deadline) {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("Test University", "United Kingdom",
                "London", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("24000.00"), "GBP", null, null, "Fall 2027", deadline);
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        return application;
    }
}
