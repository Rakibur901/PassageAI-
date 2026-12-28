package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.TravelPlanResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.ReminderRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Travel checklists of an application (F19, F20). The tasks are ordinary {@link Task}
 * rows, so status updates (F18) and reminders (F8) work without extra code.
 * Saving a plan again moves its tasks to the new date and keeps their status.
 */
@Service
public class PlanningService {

    /** Offsets are days relative to the departure date. */
    private static final List<TaskSpec> DEPARTURE_TASKS = List.of(
            new TaskSpec(-60, "Book your flight",
                    "Compare baggage allowance and student fares, and arrive a few days before classes start.",
                    Priority.HIGH),
            new TaskSpec(-45, "Arrange accommodation for your first weeks",
                    "Confirm a university room or a short stay, and keep the address for border control.",
                    Priority.HIGH),
            new TaskSpec(-30, "Buy travel and health insurance",
                    "Check what the visa and the university require, and that cover starts on the day you travel.",
                    Priority.HIGH),
            new TaskSpec(-30, "Finish health checks and vaccinations",
                    "Collect vaccination records and enough prescription medicine for the first months.",
                    Priority.MEDIUM),
            new TaskSpec(-21, "Prepare money for your first month",
                    "Arrange foreign currency and a card that works abroad, and tell your bank you are travelling.",
                    Priority.MEDIUM),
            new TaskSpec(-14, "Plan your transfer from the airport",
                    "Check whether the university offers pickup, or save the route and its cost.",
                    Priority.MEDIUM),
            new TaskSpec(-14, "Tell the university when you arrive",
                    "Share your flight details with the international office and note its emergency contact.",
                    Priority.MEDIUM),
            new TaskSpec(-10, "Copy your important documents",
                    "Make paper and digital copies of your passport, visa, offer letter, insurance and bank papers.",
                    Priority.HIGH),
            new TaskSpec(-7, "Pack within your baggage allowance",
                    "Pack for the season you arrive in, with plug adapters, and check restricted items.",
                    Priority.MEDIUM),
            new TaskSpec(-3, "Put original documents in your hand luggage",
                    "Keep your passport, visa, offer letter and proof of funds with you, never in checked bags.",
                    Priority.HIGH),
            new TaskSpec(-1, "Check in and confirm your flight",
                    "Check in online, save the boarding pass and check the terminal and departure time.",
                    Priority.HIGH));

    /** Offsets are days relative to the arrival date. */
    private static final List<TaskSpec> ARRIVAL_TASKS = List.of(
            new TaskSpec(0, "Check in to your accommodation",
                    "Photograph the room, report any damage and keep a copy of the contract.",
                    Priority.HIGH),
            new TaskSpec(0, "Tell your family and the university you arrived",
                    "Send your new address and a way to reach you.",
                    Priority.MEDIUM),
            new TaskSpec(1, "Get a local SIM card",
                    "Compare student plans. Banks and offices will ask for a local number.",
                    Priority.MEDIUM),
            new TaskSpec(2, "Set up local transport",
                    "Get a student travel card and try the route to campus before classes start.",
                    Priority.MEDIUM),
            new TaskSpec(3, "Enrol at the university",
                    "Bring your passport, visa and offer letter, and collect your student card.",
                    Priority.HIGH),
            new TaskSpec(5, "Register with the local authorities",
                    "Check whether you must register your address or collect a residence permit, and the deadline.",
                    Priority.HIGH),
            new TaskSpec(7, "Open a bank account",
                    "Ask the university for a proof of student status letter if the bank needs one.",
                    Priority.MEDIUM),
            new TaskSpec(7, "Register with a doctor",
                    "Find the nearest clinic, check what your insurance covers and save the emergency number.",
                    Priority.HIGH),
            new TaskSpec(10, "Find essential services near you",
                    "Locate a supermarket, a pharmacy, the nearest hospital and your embassy or consulate.",
                    Priority.LOW),
            new TaskSpec(14, "Join orientation and check your work rules",
                    "Meet the international office and learn how many hours your visa lets you work.",
                    Priority.MEDIUM));

    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final ReminderRepository reminderRepository;
    private final DocumentValidationService documentValidationService;
    private final Clock clock;

    public PlanningService(ApplicationRepository applicationRepository,
                           ApplicantProfileRepository profileRepository,
                           ReminderRepository reminderRepository,
                           DocumentValidationService documentValidationService,
                           Clock clock) {
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.reminderRepository = reminderRepository;
        this.documentValidationService = documentValidationService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public TravelPlanResponse departurePlan(UUID userId, UUID applicationId) {
        return departureResponse(userId, requireOwned(userId, applicationId));
    }

    /** Creates the departure checklist, or moves it to a new date. */
    @Transactional
    public TravelPlanResponse saveDeparturePlan(UUID userId, UUID applicationId,
                                                LocalDate departureDate) {
        Application application = requireOwned(userId, applicationId);
        if (departureDate.isBefore(LocalDate.now(clock))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Departure date cannot be in the past");
        }
        LocalDate arrivalDate = application.getArrivalDate();
        if (arrivalDate != null && departureDate.isAfter(arrivalDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Departure date cannot be after your arrival date. Change the arrival date first.");
        }
        application.planDeparture(departureDate);
        applyTasks(application, TaskCategory.DEPARTURE, DEPARTURE_TASKS, departureDate);
        return departureResponse(userId, applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public TravelPlanResponse arrivalPlan(UUID userId, UUID applicationId) {
        return arrivalResponse(requireOwned(userId, applicationId));
    }

    /**
     * Creates the arrival checklist, or moves it to a new date. A past date is
     * fine here: the plan is still useful when created after landing.
     */
    @Transactional
    public TravelPlanResponse saveArrivalPlan(UUID userId, UUID applicationId,
                                              LocalDate arrivalDate) {
        Application application = requireOwned(userId, applicationId);
        LocalDate departureDate = application.getDepartureDate();
        if (departureDate != null && arrivalDate.isBefore(departureDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Arrival date cannot be before your departure date");
        }
        application.planArrival(arrivalDate);
        applyTasks(application, TaskCategory.ARRIVAL, ARRIVAL_TASKS, arrivalDate);
        return arrivalResponse(applicationRepository.save(application));
    }

    private static TravelPlanResponse arrivalResponse(Application application) {
        return TravelPlanResponse.from(application, TaskCategory.ARRIVAL, List.of());
    }

    private TravelPlanResponse departureResponse(UUID userId, Application application) {
        return TravelPlanResponse.from(application, TaskCategory.DEPARTURE,
                documentValidationService.check(userId, application.getId()).requirements());
    }

    /**
     * Adds missing tasks and moves existing ones. Dates that already passed are
     * clamped to today, as in the F7 timeline. Reminders of moved tasks are
     * removed because their text holds the old date; the F8 job adds new ones.
     */
    private void applyTasks(Application application, TaskCategory category,
                            List<TaskSpec> specs, LocalDate travelDate) {
        LocalDate today = LocalDate.now(clock);
        Map<String, Task> existing = application.getTasksIn(category).stream()
                .collect(Collectors.toMap(Task::getTitle, Function.identity()));
        if (!existing.isEmpty()) {
            reminderRepository.deleteByTaskIdIn(
                    existing.values().stream().map(Task::getId).toList());
        }
        for (TaskSpec spec : specs) {
            LocalDate dueDate = travelDate.plusDays(spec.offsetDays());
            if (dueDate.isBefore(today)) {
                dueDate = today;
            }
            Task task = existing.get(spec.title());
            if (task == null) {
                application.addTask(new Task(application, category, spec.title(),
                        spec.description(), dueDate, spec.priority()));
            } else {
                task.reschedule(dueDate);
            }
        }
    }

    private Application requireOwned(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private record TaskSpec(int offsetDays, String title, String description,
                            Priority priority) {
    }
}
