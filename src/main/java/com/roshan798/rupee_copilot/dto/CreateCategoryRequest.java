package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 60, message = "Category name must be between 2 and 60 characters")
        String name,

        @NotNull(message = "Category type (EXPENSE or INCOME) is required")
        CategoryType type
) {
    public CreateCategoryRequest {
        if (name != null) {
            name = name.trim();
        }
    }
}