package com.roshan798.rupee_copilot.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "monthly_snapshots",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_snapshot_user_month_year",
                columnNames = {"user_id", "snapshot_month", "snapshot_year"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "monthly_snapshot_seq_gen")
    @SequenceGenerator(name = "monthly_snapshot_seq_gen", sequenceName = "monthly_snapshots_id_seq", allocationSize = 50)
    @Column(name = "snapshot_id")
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "snapshot_month", nullable = false)
    private Integer month;

    @Column(name = "snapshot_year", nullable = false)
    private Integer year;

    @Column(name = "total_income", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalIncome;

    @Column(name = "total_spent", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalSpent;

    @Column(name = "savings_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal savingsRate;

    @Column(name = "top_category", length = 60)
    private String topCategory;

    @Column(name = "top_merchant", length = 100)
    private String topMerchant;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}