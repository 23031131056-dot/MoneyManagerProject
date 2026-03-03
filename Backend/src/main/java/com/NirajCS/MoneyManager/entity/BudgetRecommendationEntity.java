package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity for storing budget recommendations
 */
@Entity
@Table(name = "tbl_budget_recommendations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetRecommendationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private ProfileEntity profile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private CategoryEntity category;

    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal recommendedAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal currentSpending;

    @Column(precision = 10, scale = 2)
    private BigDecimal variance; // Difference between recommended and current

    @Column(length = 50)
    private String status; // OVER_BUDGET, UNDER_BUDGET, ON_TRACK

    @Column(length = 50, nullable = false)
    private String recommendationType; // REDUCE, INCREASE, MAINTAIN

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column
    private Integer priority; // 1-5 (1 = highest)

    @Column
    private LocalDate validFrom;

    @Column
    private LocalDate validUntil;

    @Column
    private Boolean applied; // Whether user applied this recommendation

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (applied == null) {
            applied = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
