package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import io.micrometer.common.lang.NonNull;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tbl_ai_recommendations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    @Column(length = 50)
    private String recommendationType; // REDUCE_SPENDING, INCREASE_SAVINGS, CATEGORY_OPTIMIZATION, BUDGET_ADJUSTMENT

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = true)
    private CategoryEntity category;

    @NonNull
    @Column(length = 200)
    private String title;

    @NonNull
    @Column(length = 1000)
    private String description;

    @Column(columnDefinition = "TEXT")
    private String actionItems; // JSON string for list of actions

    private BigDecimal potentialSavings;

    @NonNull
    @Builder.Default
    private Integer priority = 3; // 1-5 priority score

    @NonNull
    @Builder.Default
    private Boolean isApplied = false;

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;
}
