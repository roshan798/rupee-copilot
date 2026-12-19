package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.CreateRecurringRequest;
import com.roshan798.rupee_copilot.dto.RecurringResponse;
import com.roshan798.rupee_copilot.dto.UpdateRecurringRequest;

import java.util.List;

public interface RecurringTransactionService {
    RecurringResponse create(Long userId, CreateRecurringRequest request);

    List<RecurringResponse> listAll(Long userId);

    RecurringResponse update(Long userId, Long id, UpdateRecurringRequest request);

    void delete(Long userId, Long id);
}