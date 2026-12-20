package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.AppointmentResponse;
import com.PassageAI.backend.dto.CreateAppointmentRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UpdateAppointmentRequest;
import com.PassageAI.backend.dto.UpdateAppointmentStatusRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.AppointmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Appointments for the signed-in applicant (F17). Both
 * {@code /api/applications/{id}/appointments} and {@code /api/appointments/{id}}
 * are needed, so this controller declares full paths instead of a class level
 * prefix, the same way {@code TaskController} owns {@code /api/tasks}.
 */
@RestController
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/api/applications/{applicationId}/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse schedule(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId,
            @Valid @RequestBody CreateAppointmentRequest request) {
        return appointmentService.schedule(principal.id(), applicationId, request);
    }

    @GetMapping("/api/applications/{applicationId}/appointments")
    public PageResponse<AppointmentResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return appointmentService.list(principal.id(), applicationId, page, size);
    }

    @GetMapping("/api/appointments/{id}")
    public AppointmentResponse detail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return appointmentService.detail(principal.id(), id);
    }

    @PatchMapping("/api/appointments/{id}")
    public AppointmentResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAppointmentRequest request) {
        return appointmentService.update(principal.id(), id, request);
    }

    @PatchMapping("/api/appointments/{id}/status")
    public AppointmentResponse changeStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAppointmentStatusRequest request) {
        return appointmentService.changeStatus(principal.id(), id, request.status());
    }
}
