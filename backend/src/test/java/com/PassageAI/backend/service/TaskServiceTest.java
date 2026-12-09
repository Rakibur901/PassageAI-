package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.TaskResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.TaskRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void updateStatusMovesTaskAndDraftApplicationToInProgress() {
        Fixture fixture = fixture();
        when(taskRepository.findByIdAndApplicationProfileUserId(fixture.task.getId(),
                fixture.user.getId())).thenReturn(Optional.of(fixture.task));

        TaskResponse response = taskService.updateStatus(fixture.user.getId(),
                fixture.task.getId(), TaskStatus.IN_PROGRESS);

        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(response.completedAt()).isNull();
        assertThat(fixture.task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(fixture.application.getStatus()).isEqualTo(ApplicationStatus.IN_PROGRESS);
    }

    @Test
    void updateStatusMarksDoneAndSetsCompletedAt() {
        Fixture fixture = fixture();
        when(taskRepository.findByIdAndApplicationProfileUserId(fixture.task.getId(),
                fixture.user.getId())).thenReturn(Optional.of(fixture.task));

        TaskResponse response = taskService.updateStatus(fixture.user.getId(),
                fixture.task.getId(), TaskStatus.DONE);

        assertThat(response.status()).isEqualTo(TaskStatus.DONE);
        assertThat(response.completedAt()).isNotNull();
        assertThat(fixture.task.getCompletedAt()).isNotNull();
        assertThat(fixture.application.getStatus()).isEqualTo(ApplicationStatus.IN_PROGRESS);
    }

    @Test
    void updateStatusBackToTodoClearsCompletedAt() {
        Fixture fixture = fixture();
        fixture.task.markDone();
        when(taskRepository.findByIdAndApplicationProfileUserId(fixture.task.getId(),
                fixture.user.getId())).thenReturn(Optional.of(fixture.task));

        TaskResponse response = taskService.updateStatus(fixture.user.getId(),
                fixture.task.getId(), TaskStatus.TODO);

        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.completedAt()).isNull();
        assertThat(fixture.task.getCompletedAt()).isNull();
    }

    @Test
    void updateStatusRejectsTheDerivedOverdueStatus() {
        Fixture fixture = fixture();

        ApiException exception = assertThrows(ApiException.class,
                () -> taskService.updateStatus(fixture.user.getId(),
                        fixture.task.getId(), TaskStatus.OVERDUE));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("TODO, IN_PROGRESS or DONE");
        verifyNoInteractions(taskRepository);
    }

    @Test
    void updateStatusRejectsAnUnknownOrUnownedTask() {
        Fixture fixture = fixture();
        when(taskRepository.findByIdAndApplicationProfileUserId(fixture.task.getId(),
                fixture.user.getId())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> taskService.updateStatus(fixture.user.getId(), fixture.task.getId(),
                        TaskStatus.DONE));

        assertThat(exception.getMessage()).isEqualTo("Task not found");
    }

    @Test
    void updateStatusKeepsAnApplicationThatAlreadyMovedOn() {
        Fixture fixture = fixture();
        fixture.application.changeStatus(ApplicationStatus.SUBMITTED);
        when(taskRepository.findByIdAndApplicationProfileUserId(fixture.task.getId(),
                fixture.user.getId())).thenReturn(Optional.of(fixture.task));

        taskService.updateStatus(fixture.user.getId(), fixture.task.getId(), TaskStatus.DONE);

        assertThat(fixture.application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("Test University", "United Kingdom", "London",
                null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP", null, null,
                "Fall 2027", LocalDate.now().plusDays(200));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        Task task = new Task(application, TaskCategory.APPLICATION, "Submit application",
                "Send the form", LocalDate.now().plusDays(10), Priority.HIGH);
        ReflectionTestUtils.setField(task, "id", UUID.randomUUID());
        return new Fixture(user, application, task);
    }

    private record Fixture(User user, Application application, Task task) {
    }
}
