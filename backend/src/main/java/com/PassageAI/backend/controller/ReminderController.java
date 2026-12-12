package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReminderResponse;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.ReminderService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in applicant's in-app reminders (F8). */
@RestController
@RequestMapping("/api/reminders")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public PageResponse<ReminderResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @RequestParam(required = false) ReminderStatus status) {
        return reminderService.list(principal.id(), status, page, size);
    }

    @PatchMapping("/{id}/dismiss")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismiss(@AuthenticationPrincipal UserPrincipal principal,
                        @PathVariable UUID id) {
        reminderService.dismiss(principal.id(), id);
    }
}
