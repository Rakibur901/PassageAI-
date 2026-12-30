package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DigestPreferenceResponse;
import com.PassageAI.backend.dto.DigestSendResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.ShortlistedScholarship;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ShortlistedScholarshipRepository;
import com.PassageAI.backend.repository.TaskRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeadlineDigestServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-30T09:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicantProfileRepository profileRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ShortlistedScholarshipRepository shortlistRepository;
    @Mock
    private EmailService emailService;

    private User user;
    private UUID userId;
    private DeadlineDigestService service;

    @BeforeEach
    void setUp() throws Exception {
        user = new User("applicant@example.com", "hashed", Role.APPLICANT);
        userId = UUID.randomUUID();
        setId(user, userId);

        service = new DeadlineDigestService(
                userRepository,
                profileRepository,
                taskRepository,
                shortlistRepository,
                emailService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                "https://passageai-one.vercel.app/");
    }

    @Test
    void updatesAndReadsWeeklyDigestPreference() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(emailService.isConfigured()).thenReturn(true);

        DigestPreferenceResponse updated = service.updatePreference(userId, true);

        assertThat(updated.enabled()).isTrue();
        assertThat(updated.emailConfigured()).isTrue();
        assertThat(user.isWeeklyDigestEnabled()).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void sendNowIncludesEscapedTasksAndClosingScholarships() throws Exception {
        ApplicantProfile profile = mock(ApplicantProfile.class);
        UUID profileId = UUID.randomUUID();
        when(profile.getId()).thenReturn(profileId);

        University university = mock(University.class);
        when(university.getName()).thenReturn("ETH <Zurich>");
        Application application = mock(Application.class);
        when(application.getUniversity()).thenReturn(university);

        Task task = mock(Task.class);
        when(task.getTitle()).thenReturn("Submit <SOP> & transcript");
        when(task.getDueDate()).thenReturn(TODAY.plusDays(4));
        when(task.getApplication()).thenReturn(application);

        Scholarship closingSoon = mock(Scholarship.class);
        when(closingSoon.getName()).thenReturn("Global Excellence Award");
        when(closingSoon.getCountry()).thenReturn("Switzerland");
        when(closingSoon.getDeadline()).thenReturn(TODAY.plusDays(10));

        Scholarship tooFar = mock(Scholarship.class);
        when(tooFar.getDeadline()).thenReturn(TODAY.plusDays(45));

        ShortlistedScholarship s1 = mock(ShortlistedScholarship.class);
        when(s1.getScholarship()).thenReturn(closingSoon);
        ShortlistedScholarship s2 = mock(ShortlistedScholarship.class);
        when(s2.getScholarship()).thenReturn(tooFar);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taskRepository.findUpcomingByUserId(userId, TODAY.plusDays(14))).thenReturn(List.of(task));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(shortlistRepository.findByProfileIdOrderByCreatedAtDesc(profileId)).thenReturn(List.of(s1, s2));
        when(emailService.isConfigured()).thenReturn(true);

        DigestSendResponse response = service.sendNow(userId);

        assertThat(response.taskCount()).isEqualTo(1);
        assertThat(response.scholarshipCount()).isEqualTo(1);
        assertThat(response.message()).contains("1 task, 1 closing scholarship");
        assertThat(user.getLastDigestSentAt()).isEqualTo(NOW);

        ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendDeadlineDigest(
                eq("applicant@example.com"),
                subjectCaptor.capture(),
                any(),
                htmlCaptor.capture());

        assertThat(subjectCaptor.getValue()).contains("2 upcoming deadlines");
        assertThat(htmlCaptor.getValue())
                .contains("Submit &lt;SOP&gt; &amp; transcript")
                .contains("ETH &lt;Zurich&gt;")
                .contains("Global Excellence Award")
                .doesNotContain("<SOP>");
    }

    @Test
    void sendNowEnforcesManualCooldown() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taskRepository.findUpcomingByUserId(eq(userId), any())).thenReturn(List.of());
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        service.sendNow(userId);

        assertThatThrownBy(() -> service.sendNow(userId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("wait a couple of minutes");
    }

    @Test
    void scheduledDigestSkipsRecentAndEmptyUsers() throws Exception {
        User recentlySent = new User("recent@example.com", "h", Role.APPLICANT);
        setId(recentlySent, UUID.randomUUID());
        recentlySent.setWeeklyDigestEnabled(true);
        recentlySent.recordDigestSent(NOW.minus(Duration.ofDays(2)));

        User emptyUser = new User("empty@example.com", "h", Role.APPLICANT);
        setId(emptyUser, UUID.randomUUID());
        emptyUser.setWeeklyDigestEnabled(true);

        when(userRepository.findByWeeklyDigestEnabledTrue()).thenReturn(List.of(recentlySent, emptyUser));
        when(taskRepository.findUpcomingByUserId(eq(emptyUser.getId()), any())).thenReturn(List.of());
        when(profileRepository.findByUserId(emptyUser.getId())).thenReturn(Optional.empty());

        int count = service.sendWeeklyDigests();

        assertThat(count).isZero();
        verify(emailService, never()).sendDeadlineDigest(any(), any(), any(), any());
    }

    private static void setId(User target, UUID id) throws Exception {
        Field idField = User.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(target, id);
    }
}
