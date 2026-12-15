package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.CategoryResponse;
import com.roshan798.rupee_copilot.dto.CreateCategoryRequest;
import com.roshan798.rupee_copilot.dto.UpdateCategoryRequest;
import com.roshan798.rupee_copilot.entity.CategoryType;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> getCategoriesForUser(Long userId, CategoryType type);

    CategoryResponse createCustomCategory(Long userId, CreateCategoryRequest request);

    CategoryResponse updateCustomCategory(Long userId, Long categoryId, UpdateCategoryRequest request);

    void deleteCustomCategory(Long userId, Long categoryId);
}