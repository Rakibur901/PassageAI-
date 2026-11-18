package com.passageai.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.passageai.dto.PagedResponse;
import com.passageai.dto.ScholarshipResponse;
import com.passageai.repository.UserRepository;
import com.passageai.service.ScholarshipService;

/**
 * F6 – Scholarship Management REST Controller.
 *
 * <p>MVC role: Controller — validates request shape, resolves the caller's
 * identity from the JWT principal, delegates all business logic to
 * {@link ScholarshipService}, and returns DTOs. No SQL or business rules
 * live here.</p>
 *
 * <p>Public (no auth required): GET /api/v1/scholarships/**</p>
 * <p>Authenticated: POST/DELETE /api/v1/me/saved-scholarships/**</p>
 */
@RestController
@RequestMapping("/api/v1")
public class ScholarshipController {

    private final ScholarshipService scholarshipService;
    private final UserRepository     userRepository;

    public ScholarshipController(ScholarshipService scholarshipService,
                                  UserRepository userRepository) {
        this.scholarshipService = scholarshipService;
        this.userRepository     = userRepository;
    }

    // ----------------------------------------------------------------
    // Public endpoints — browse scholarships
    // ----------------------------------------------------------------

    /**
     * GET /api/v1/scholarships
     * List approved scholarships with optional filters.
     *
     * Query params:
     *   country     — ISO-2 country code  (e.g. US, GB)
     *   level       — academic level       (BACHELOR, MASTER, PHD, …)
     *   fundingType — funding type         (FULL, PARTIAL, …)
     *   search      — partial name/provider text
     *   page        — 0-based page (default 0)
     *   size        — page size (default 12, max 50)
     */
    @GetMapping("/scholarships")
    public PagedResponse<ScholarshipResponse> list(
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String fundingType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "12") int size,
            Principal principal) {

        UUID userId = resolveUserId(principal);
        return scholarshipService.list(country, level, fundingType, search, page, size, userId);
    }

    /**
     * GET /api/v1/scholarships/{id}
     * Full detail for a single approved scholarship.
     */
    @GetMapping("/scholarships/{id}")
    public ScholarshipResponse getOne(@PathVariable UUID id, Principal principal) {
        UUID userId = resolveUserId(principal);
        return scholarshipService.getById(id, userId);
    }

    /**
     * GET /api/v1/scholarships/compare?ids=UUID,UUID,...
     * Side-by-side comparison for 2–4 scholarships.
     */
    @GetMapping("/scholarships/compare")
    public List<ScholarshipResponse> compare(
            @RequestParam List<UUID> ids,
            Principal principal) {
        UUID userId = resolveUserId(principal);
        return scholarshipService.compare(ids, userId);
    }

    // ----------------------------------------------------------------
    // Authenticated endpoints — saved scholarships
    // ----------------------------------------------------------------

    /**
     * GET /api/v1/me/saved-scholarships
     * List all scholarships saved by the authenticated user.
     */
    @GetMapping("/me/saved-scholarships")
    public List<ScholarshipResponse> listSaved(Principal principal) {
        UUID userId = requireUserId(principal);
        return scholarshipService.listSaved(userId);
    }

    /**
     * POST /api/v1/me/saved-scholarships/{scholarshipId}
     * Save a scholarship to the authenticated user's shortlist.
     */
    @PostMapping("/me/saved-scholarships/{scholarshipId}")
    public ResponseEntity<Void> save(
            @PathVariable UUID scholarshipId,
            Principal principal) {
        UUID userId = requireUserId(principal);
        scholarshipService.save(userId, scholarshipId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * DELETE /api/v1/me/saved-scholarships/{scholarshipId}
     * Remove a scholarship from the authenticated user's shortlist.
     */
    @DeleteMapping("/me/saved-scholarships/{scholarshipId}")
    public ResponseEntity<Void> unsave(
            @PathVariable UUID scholarshipId,
            Principal principal) {
        UUID userId = requireUserId(principal);
        scholarshipService.unsave(userId, scholarshipId);
        return ResponseEntity.noContent().build();
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    /** Resolves the caller to a UUID if authenticated; null otherwise. */
    private UUID resolveUserId(Principal principal) {
        if (principal == null) return null;
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .map(u -> u.getId())
                .orElse(null);
    }

    /** Resolves the caller to a UUID; throws 401 if unauthenticated. */
    private UUID requireUserId(Principal principal) {
        UUID id = resolveUserId(principal);
        if (id == null) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Authentication required.");
        }
        return id;
    }
}
