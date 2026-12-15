package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.CategoryResponse;
import com.roshan798.rupee_copilot.dto.CreateCategoryRequest;
import com.roshan798.rupee_copilot.dto.UpdateCategoryRequest;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getCategories(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) CategoryType type
    ) {
        log.info("GET /api/v1/categories for userId={}, type={}", principal.getUserId(), type);
        List<CategoryResponse> categories = categoryService.getCategoriesForUser(principal.getUserId(), type);
        return ResponseEntity.ok(ApiResponse.ok("Categories fetched successfully", categories));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        log.info("POST /api/v1/categories for userId={}, name={}", principal.getUserId(), request.name());
        CategoryResponse created = categoryService.createCustomCategory(principal.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Custom category created successfully", created));
    }

    @PatchMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long categoryId,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        log.info("PATCH /api/v1/categories/{} for userId={}", categoryId, principal.getUserId());
        CategoryResponse updated = categoryService.updateCustomCategory(principal.getUserId(), categoryId, request);
        return ResponseEntity.ok(ApiResponse.ok("Custom category updated successfully", updated));
    }

    @DeleteMapping("/{categoryId}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long categoryId
    ) {
        log.info("DELETE /api/v1/categories/{} for userId={}", categoryId, principal.getUserId());
        categoryService.deleteCustomCategory(principal.getUserId(), categoryId);
        return ResponseEntity.ok(ApiResponse.ok("Custom category deleted successfully", null));
    }
}