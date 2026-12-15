package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.ChangePasswordRequest;
import com.roshan798.rupee_copilot.dto.UpdateUserProfileRequest;
import com.roshan798.rupee_copilot.dto.UserResponse;
import com.roshan798.rupee_copilot.entity.AccountStatus;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        log.info("GET /api/v1/users/me request received for email={}", principal.getUsername());
        UserResponse user = userService.getUserById(principal.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("User profile fetched", user));
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMyProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        log.info("PATCH /api/v1/users/me request received for userId={}", principal.getUserId());
        UserResponse updated = userService.updateProfile(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully", updated));
    }

    @PatchMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>> changeMyPassword(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        log.info("PATCH /api/v1/users/me/password request received for userId={}", principal.getUserId());
        userService.changePassword(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully. Please log in again.", null));
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deactivateMyAccount(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        log.info("DELETE /api/v1/users/me request received for userId={}", principal.getUserId());
        userService.deactivateAccount(principal.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("Account deactivated successfully", null));
    }


    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getAllUsers(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Users fetched", userService.getAllUsers(pageable)));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok("User fetched", userService.getUserById(userId)));
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable Long userId,
            @RequestParam AccountStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Account status updated", userService.updateAccountStatus(userId, status)));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> hardDeleteUser(@PathVariable Long userId) {
        userService.hardDeleteUser(userId);
        return ResponseEntity.ok(ApiResponse.ok("User permanently deleted", null));
    }
}