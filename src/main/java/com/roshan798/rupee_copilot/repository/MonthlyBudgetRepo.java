package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.MonthlyBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MonthlyBudgetRepo extends JpaRepository<MonthlyBudget, Long> {

    @Query("""
            SELECT b FROM MonthlyBudget b
            LEFT JOIN FETCH b.category
            WHERE b.user.userId = :userId
              AND b.month = :month
              AND b.year = :year
            ORDER BY CASE WHEN b.category IS NULL THEN 0 ELSE 1 END, b.category.name ASC
            """)
    List<MonthlyBudget> findAllForUserAndPeriod(
            @Param("userId") Long userId,
            @Param("month") Integer month,
            @Param("year") Integer year
    );

    Optional<MonthlyBudget> findByUser_UserIdAndCategory_IdAndMonthAndYear(
            Long userId, Long categoryId, Integer month, Integer year
    );

    Optional<MonthlyBudget> findByUser_UserIdAndCategoryIsNullAndMonthAndYear(
            Long userId, Integer month, Integer year
    );
}