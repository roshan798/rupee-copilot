package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.dto.CategoryResponse;
import com.roshan798.rupee_copilot.dto.CreateCategoryRequest;
import com.roshan798.rupee_copilot.dto.UpdateCategoryRequest;
import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.DuplicateResourceException;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.repository.CategoryRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepo categoryRepo;
    private final UserRepo userRepo;

    @Transactional(readOnly = true)
    @Override
    public List<CategoryResponse> getCategoriesForUser(Long userId, CategoryType type) {
        List<Category> categories = (type != null)
                ? categoryRepo.findAllAvailableForUserByType(userId, type)
                : categoryRepo.findAllAvailableForUser(userId);

        return categories.stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    @Override
    public CategoryResponse createCustomCategory(Long userId, CreateCategoryRequest request) {
        if (categoryRepo.existsDuplicateForUser(userId, request.name(), request.type())) {
            throw new DuplicateResourceException(
                    "Category '" + request.name() + "' already exists for type " + request.type()
            );
        }

        User userRef = userRepo.getReferenceById(userId);

        Category category = Category.builder()
                .name(request.name())
                .type(request.type())
                .isSystemDefault(false)
                .user(userRef)
                .build();

        Category saved = categoryRepo.save(category);
        log.info("Created custom category id={} ('{}', {}) for userId={}",
                saved.getId(), saved.getName(), saved.getType(), userId);

        return CategoryResponse.from(saved);
    }

    @Transactional
    @Override
    public CategoryResponse updateCustomCategory(Long userId, Long categoryId, UpdateCategoryRequest request) {
        Category category = getOwnedCustomCategory(userId, categoryId);

        String targetName = (request.name() != null && !request.name().isBlank())
                ? request.name()
                : category.getName();
        CategoryType targetType = (request.type() != null)
                ? request.type()
                : category.getType();

        boolean changed = !targetName.equalsIgnoreCase(category.getName()) || targetType != category.getType();
        if (changed && categoryRepo.existsDuplicateForUser(userId, targetName, targetType)) {
            throw new DuplicateResourceException(
                    "Category '" + targetName + "' already exists for type " + targetType
            );
        }

        category.setName(targetName);
        category.setType(targetType);

        Category updated = categoryRepo.save(category);
        log.info("Updated custom category id={} ('{}', {}) for userId={}",
                updated.getId(), updated.getName(), updated.getType(), userId);

        return CategoryResponse.from(updated);
    }

    @Transactional
    @Override
    public void deleteCustomCategory(Long userId, Long categoryId) {
        Category category = getOwnedCustomCategory(userId, categoryId);
        categoryRepo.delete(category);
        log.info("Deleted custom category id={} for userId={}", categoryId, userId);
    }

    private Category getOwnedCustomCategory(Long userId, Long categoryId) {
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        if (category.isSystemDefault()
                || category.getUser() == null
                || !category.getUser().getUserId().equals(userId)) {
            throw new AccessDeniedException("You can only modify or delete your own custom categories");
        }

        return category;
    }
}