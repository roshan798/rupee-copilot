package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.RecurringTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringTransactionRepo extends JpaRepository<RecurringTransaction, Long> {

    @Query("""
            SELECT r FROM RecurringTransaction r
            JOIN FETCH r.category
            WHERE r.user.userId = :userId
            ORDER BY r.nextRunDate ASC
            """)
    List<RecurringTransaction> findAllByUserId(@Param("userId") Long userId);

    Optional<RecurringTransaction> findByIdAndUser_UserId(Long id, Long userId);

    @Query("""
            SELECT r FROM RecurringTransaction r
            JOIN FETCH r.category
            JOIN FETCH r.user
            WHERE r.active = true AND r.nextRunDate <= :today
            """)
    List<RecurringTransaction> findDueTransactions(@Param("today") LocalDate today);
}