package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.AuthResponse;
import com.PassageAI.backend.dto.ChangePasswordRequest;
import com.PassageAI.backend.dto.DeleteAccountRequest;
import com.PassageAI.backend.dto.UserDataExportResponse;
import com.PassageAI.backend.dto.UserResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.AccountSecurityService;
import com.PassageAI.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AccountSecurityService accountSecurityService;

    public UserController(UserService userService,
                          AccountSecurityService accountSecurityService) {
        this.userService = userService;
        this.accountSecurityService = accountSecurityService;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.getById(principal.id());
    }

    @PostMapping("/me/password")
    public AuthResponse changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        return accountSecurityService.changePassword(principal.id(), request);
    }

    @GetMapping("/me/export")
    public ResponseEntity<UserDataExportResponse> exportMyData(
            @AuthenticationPrincipal UserPrincipal principal) {
        UserDataExportResponse data = accountSecurityService.exportUserData(principal.id());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("passageai-my-data.json")
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(data);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyAccount(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DeleteAccountRequest request) {
        accountSecurityService.deleteAccount(principal.id(), request);
    }
}
