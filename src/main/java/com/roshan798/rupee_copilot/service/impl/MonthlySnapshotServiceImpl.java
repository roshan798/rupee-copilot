package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.dto.MonthlySnapshotResponse;
import com.roshan798.rupee_copilot.entity.MonthlySnapshot;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.repository.MonthlySnapshotRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.MonthlySnapshotService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MonthlySnapshotServiceImpl implements MonthlySnapshotService {

    private final MonthlySnapshotRepo snapshotRepo;
    private final UserRepo userRepo;

    @Override
    @Transactional(readOnly = true)
    public List<MonthlySnapshotResponse> getMySnapshots() {
        Long userId = getCurrentUserId();
        return snapshotRepo.findByUserIdOrderByYearDescMonthDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlySnapshotResponse getSnapshot(int year, int month) {
        Long userId = getCurrentUserId();
        MonthlySnapshot snapshot = snapshotRepo
                .findByUserIdAndYearAndMonth(userId, year, month)
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Monthly snapshot not found for %d-%02d", year, month)
                ));
        return toResponse(snapshot);
    }

    private Long getCurrentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return user.getUserId();
    }

    private MonthlySnapshotResponse toResponse(MonthlySnapshot s) {
        return new MonthlySnapshotResponse(
                s.getId(),
                s.getYear(),
                s.getMonth(),
                s.getTotalIncome(),
                s.getTotalSpent(),
                s.getSavingsRate(),
                s.getTopCategory(),
                s.getTopMerchant(),
                s.getCreatedAt()
        );
    }
}