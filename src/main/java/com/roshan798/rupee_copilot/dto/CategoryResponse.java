package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;

import java.time.Instant;

public record CategoryResponse(
        Long id,
        String name,
        CategoryType type,
        boolean isSystemDefault,
        Instant createdAt
) {
    public static CategoryResponse from(Category category) {
        if (category == null) {
            return null;
        }

        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType(),
                category.isSystemDefault(),
                category.getCreatedAt()
        );
    }
}