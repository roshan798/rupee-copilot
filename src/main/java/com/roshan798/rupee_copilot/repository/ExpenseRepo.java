package com.roshan798.rupee_copilot.repository;


import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.MerchantSpendSummary;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepo extends JpaRepository<Expense, Long> {

    // Ownership-safe lookup for PUT / DELETE
    Optional<Expense> findByIdAndUser_UserId(Long id, Long userId);

    // Paginated ledger search with optional date range & category filter
    @Query(
            value = """
                    SELECT e FROM Expense e
                    JOIN FETCH e.category c
                    WHERE e.user.userId = :userId
                      AND (CAST(:startDate AS date) IS NULL OR e.transactionDate >= :startDate)
                      AND (CAST(:endDate AS date) IS NULL OR e.transactionDate <= :endDate)
                      AND (CAST(:categoryId AS long) IS NULL OR c.id = :categoryId)
                    """,
            countQuery = """
                    SELECT COUNT(e) FROM Expense e
                    WHERE e.user.userId = :userId
                      AND (CAST(:startDate AS date) IS NULL OR e.transactionDate >= :startDate)
                      AND (CAST(:endDate AS date) IS NULL OR e.transactionDate <= :endDate)
                      AND (CAST(:categoryId AS long) IS NULL OR e.category.id = :categoryId)
                    """
    )
    Page<Expense> findExpensesWithFilters(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId,
            Pageable pageable
    );

    // Category spending breakdown (for Dashboard / Analytics charts)
    @Query("""
            SELECT new com.roshan798.rupee_copilot.dto.CategorySpendSummary(
                e.category.id,
                e.category.name,
                SUM(e.amount)
            )
            FROM Expense e
            WHERE e.user.userId = :userId
              AND e.category.type = :type
              AND e.transactionDate BETWEEN :startDate AND :endDate
            GROUP BY e.category.id, e.category.name
            ORDER BY SUM(e.amount) DESC
            """)
    List<CategorySpendSummary> sumByCategoryBetweenDates(
            @Param("userId") Long userId,
            @Param("type") CategoryType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Total EXPENSE or INCOME in a date range (COALESCE avoids null when empty)
    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.user.userId = :userId
              AND e.category.type = :type
              AND e.transactionDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal sumTotalByTypeBetweenDates(
            @Param("userId") Long userId,
            @Param("type") CategoryType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Category deletion guard (for CategoryServiceImpl.deleteCustomCategory)
    boolean existsByCategory_Id(Long categoryId);

    // Top merchants by spend within a date range (use PageRequest.of(0, 5) for top 5)
    @Query("""
            SELECT new com.roshan798.rupee_copilot.dto.MerchantSpendSummary(
                e.merchant,
                SUM(e.amount),
                COUNT(e.id)
            )
            FROM Expense e
            WHERE e.user.userId = :userId
              AND e.category.type = :type
              AND e.transactionDate BETWEEN :startDate AND :endDate
              AND e.merchant IS NOT NULL
              AND TRIM(e.merchant) <> ''
            GROUP BY e.merchant
            ORDER BY SUM(e.amount) DESC
            """)
    List<MerchantSpendSummary> findTopMerchantsBetweenDates(
            @Param("userId") Long userId,
            @Param("type") CategoryType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );
}