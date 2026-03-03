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
 * Entity for storing category-specific ML model metrics
 * Enables training separate models for each expense category
 */
@Entity
@Table(name = "tbl_category_ml_models")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryMLModelEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private ProfileEntity profile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryEntity category;

    @Column(nullable = false)
    private String modelName;

    @Column(nullable = false)
    private String modelType; // LINEAR_REGRESSION, MOVING_AVERAGE, etc.

    // Model Metrics
    @Column(nullable = false)
    private Integer trainingSamplesCount;

    @Column(precision = 10, scale = 2)
    private BigDecimal accuracy;

    @Column(precision = 10, scale = 2)
    private BigDecimal meanAbsoluteError;

    @Column(precision = 10, scale = 2)
    private BigDecimal meanSquaredError;

    @Column(precision = 10, scale = 2)
    private BigDecimal rootMeanSquaredError;

    // Category-specific metrics
    @Column(precision = 10, scale = 2)
    private BigDecimal averageCategorySpending;

    @Column(precision = 10, scale = 2)
    private BigDecimal categorySpendingStdDev;

    @Column(length = 50)
    private String spendingFrequency; // DAILY, WEEKLY, MONTHLY, OCCASIONAL

    // Model metadata
    @Column(columnDefinition = "TEXT")
    private String features; // JSON array of feature names

    @Column(columnDefinition = "TEXT")
    private String featureImportance; // JSON object with feature importance scores

    @Column(columnDefinition = "TEXT")
    private String hyperparameters; // JSON object with model hyperparameters

    // Status tracking
    @Column(nullable = false, length = 20)
    private String modelStatus; // ACTIVE, INACTIVE, DEPRECATED

    @Column(nullable = false, length = 20)
    private String trainingStatus; // COMPLETED, FAILED, IN_PROGRESS

    @Column(nullable = false)
    private LocalDateTime lastRetrainingDate;

    @Column(nullable = false)
    private Integer daysSinceLastRetrain;

    @Column(nullable = false)
    private Boolean requiresRetrain;

    // Prediction tracking
    @Column(nullable = false)
    private Integer predictionsCount;

    @Column(precision = 10, scale = 2)
    private BigDecimal lastPrediction;

    private LocalDate lastPredictionDate;

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
