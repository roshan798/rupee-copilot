package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.aspect.Auditable;
import com.roshan798.rupee_copilot.dto.CreateRecurringRequest;
import com.roshan798.rupee_copilot.dto.RecurringResponse;
import com.roshan798.rupee_copilot.dto.UpdateRecurringRequest;
import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.RecurringTransaction;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.repository.CategoryRepo;
import com.roshan798.rupee_copilot.repository.RecurringTransactionRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.RecurringTransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecurringTransactionServiceImpl implements RecurringTransactionService {

    private final RecurringTransactionRepo recurringRepo;
    private final CategoryRepo categoryRepo;
    private final UserRepo userRepo;

    @Override
    @Transactional
    @Auditable(action = "RECURRING_CREATED", entityType = "RecurringTransaction")
    public RecurringResponse create(Long userId, CreateRecurringRequest request) {
        Category category = getAccessibleCategory(userId, request.categoryId());
        User userRef = userRepo.getReferenceById(userId);

        RecurringTransaction saved = recurringRepo.save(RecurringTransaction.builder()
                .amount(request.amount())
                .description(request.description())
                .merchant(request.merchant())
                .paymentMethod(request.paymentMethod())
                .frequency(request.frequency())
                .nextRunDate(request.nextRunDate())
                .active(true)
                .user(userRef)
                .category(category)
                .build());

        return RecurringResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecurringResponse> listAll(Long userId) {
        return recurringRepo.findAllByUserId(userId).stream()
                .map(RecurringResponse::from)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(action = "RECURRING_UPDATED", entityType = "RecurringTransaction")
    public RecurringResponse update(Long userId, Long id, UpdateRecurringRequest request) {
        RecurringTransaction rt = recurringRepo.findByIdAndUser_UserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction not found with id: " + id));

        if (request.amount() != null) rt.setAmount(request.amount());
        if (request.description() != null) rt.setDescription(request.description());
        if (request.merchant() != null) rt.setMerchant(request.merchant());
        if (request.paymentMethod() != null) rt.setPaymentMethod(request.paymentMethod());
        if (request.frequency() != null) rt.setFrequency(request.frequency());
        if (request.nextRunDate() != null) rt.setNextRunDate(request.nextRunDate());
        if (request.active() != null) rt.setActive(request.active());
        if (request.categoryId() != null && !request.categoryId().equals(rt.getCategory().getId())) {
            rt.setCategory(getAccessibleCategory(userId, request.categoryId()));
        }

        return RecurringResponse.from(recurringRepo.save(rt));
    }

    @Override
    @Transactional
    @Auditable(action = "RECURRING_DELETED", entityType = "RecurringTransaction")
    public void delete(Long userId, Long id) {
        RecurringTransaction rt = recurringRepo.findByIdAndUser_UserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction not found with id: " + id));
        recurringRepo.delete(rt);
    }

    private Category getAccessibleCategory(Long userId, Long categoryId) {
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
        boolean accessible = category.isSystemDefault()
                || (category.getUser() != null && category.getUser().getUserId().equals(userId));
        if (!accessible) {
            throw new AccessDeniedException("You do not have access to use this category");
        }
        return category;
    }
}