package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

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

/**
 * Entity to store ML model metrics and training data
 */
@Entity
@Table(name = "tbl_ml_model_metrics")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MLModelMetricsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    @Column(length = 100)
    private String modelName; // e.g., "DailyExpensePredictor_v1"

    @NonNull
    @Column(length = 50)
    private String modelType; // LINEAR_REGRESSION, DECISION_TREE, NEURAL_NETWORK, ENSEMBLE

    // Training metrics
    @NonNull
    private Integer trainingSamplesCount; // Number of training samples used

    private BigDecimal accuracy; // Model accuracy (0-100)

    private BigDecimal precision; // Precision metric

    private BigDecimal recall; // Recall metric

    private BigDecimal f1Score; // F1 score

    private BigDecimal meanSquaredError; // MSE for regression models

    private BigDecimal rootMeanSquaredError; // RMSE

    private BigDecimal meanAbsoluteError; // MAE

    // Cross-validation scores
    private BigDecimal crossValidationScore;

    @Column(length = 50)
    private String validationStrategy; // K_FOLD, STRATIFIED_K_FOLD, TIME_SERIES

    // Model configuration
    @Column(columnDefinition = "TEXT")
    private String features; // JSON array of feature names used in training

    @Column(columnDefinition = "TEXT")
    private String hyperparameters; // JSON object of model hyperparameters

    @Column(columnDefinition = "TEXT")
    private String featureImportance; // JSON with feature importance scores

    // Performance data
    private Integer predictionsCount; // Number of predictions made

    private BigDecimal predictionAccuracy; // Accuracy of actual predictions

    private BigDecimal averagePredictionError; // Average error in predictions

    // Training data info
    private Integer dataSourceMonths; // Number of months of data used for training

    @NonNull
    @Column(length = 50)
    private String modelStatus; // ACTIVE, INACTIVE, RETRAINING, ARCHIVED

    @NonNull
    @Column(length = 50)
    @Builder.Default
    private String trainingStatus = "PENDING"; // PENDING, IN_PROGRESS, COMPLETED, FAILED

    @Column(columnDefinition = "TEXT")
    private String trainingLog; // Log of training process

    private LocalDateTime lastRetrainingDate;

    private Integer daysSinceLastRetrain; // Days since last model retrain

    private Boolean requiresRetrain; // Flag if model needs retraining

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
