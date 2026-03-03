package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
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
@Table(name = "tbl_spending_analytics")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpendingAnalyticsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = true)
    private CategoryEntity category;

    @NonNull
    @Column(length = 20)
    private String period; // DAILY, WEEKLY, MONTHLY

    @NonNull
    private LocalDate periodStart;

    @NonNull
    private LocalDate periodEnd;

    @NonNull
    private BigDecimal totalAmount;

    @NonNull
    private Integer transactionCount;

    private BigDecimal averageTransaction;

    private BigDecimal comparisonToPrevious; // Percentage change from previous period

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
