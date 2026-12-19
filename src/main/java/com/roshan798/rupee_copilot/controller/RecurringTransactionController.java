package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.CreateRecurringRequest;
import com.roshan798.rupee_copilot.dto.RecurringResponse;
import com.roshan798.rupee_copilot.dto.UpdateRecurringRequest;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.RecurringTransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recurring")
@RequiredArgsConstructor
public class RecurringTransactionController {

    private final RecurringTransactionService recurringService;

    @PostMapping
    public ResponseEntity<ApiResponse<RecurringResponse>> create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateRecurringRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Recurring transaction created", recurringService.create(principal.getUserId(), request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RecurringResponse>>> listAll(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Recurring transactions fetched", recurringService.listAll(principal.getUserId())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RecurringResponse>> update(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRecurringRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Recurring transaction updated", recurringService.update(principal.getUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id
    ) {
        recurringService.delete(principal.getUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Recurring transaction deleted", null));
    }
}