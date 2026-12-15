package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.CategoryType;
import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(
        @Size(min = 2, max = 60, message = "Category name must be between 2 and 60 characters")
        String name,

        CategoryType type
) {
    public UpdateCategoryRequest {
        if (name != null) {
            name = name.trim();
        }
    }
}