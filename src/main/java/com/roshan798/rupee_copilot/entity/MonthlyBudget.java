package com.roshan798.rupee_copilot.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "monthly_budgets",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_budget_user_category_month_year",
                        columnNames = {"user_id", "category_id", "budget_month", "budget_year"}
                )
        },
        indexes = {
                @Index(name = "idx_budgets_user_period", columnList = "user_id, budget_year, budget_month")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "monthly_budget_seq_gen")
    @SequenceGenerator(name = "monthly_budget_seq_gen", sequenceName = "monthly_budgets_id_seq", allocationSize = 50)
    @Column(name = "budget_id")
    private Long id;

    @Column(name = "budget_month", nullable = false)
    private Integer month;

    @Column(name = "budget_year", nullable = false)
    private Integer year;

    @Column(name = "limit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal limitAmount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Nullable: null represents the overall monthly budget across all EXPENSE categories
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
/*
CREATE UNIQUE INDEX uk_overall_budget_per_month
ON monthly_budgets (user_id, budget_month, budget_year)
WHERE category_id IS NULL;

run this on postgre
 */