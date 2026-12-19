package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.MonthlySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlySnapshotRepo extends JpaRepository<MonthlySnapshot, Long> {
    boolean existsByUserIdAndMonthAndYear(Long userId, Integer month, Integer year);

    List<MonthlySnapshot> findByUserIdOrderByYearDescMonthDesc(Long userId);

    Optional<MonthlySnapshot> findByUserIdAndYearAndMonth(
            Long userId, int year, int month
    );
}