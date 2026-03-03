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

/**
 * Entity to store ML model predictions for daily expenses
 */
@Entity
@Table(name = "tbl_expense_predictions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpensePredictionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    private LocalDate predictionDate; // Date being predicted for

    // Predictions
    @NonNull
    private BigDecimal predictedDailyExpense; // Predicted total daily expense

    private BigDecimal actualDailyExpense; // Actual expense (filled later)

    private BigDecimal predictionError; // Actual - Predicted

    private BigDecimal predictionErrorPercentage; // Error as percentage

    // Category predictions
    @Column(columnDefinition = "TEXT")
    private String categoryPredictions; // JSON: {"Food": 500, "Transport": 200, ...}

    @Column(columnDefinition = "TEXT")
    private String actualCategoryExpenses; // JSON: actual by category (filled later)

    // Confidence metrics
    private BigDecimal confidence; // Model confidence (0-100%)

    @Column(length = 50)
    private String riskLevel; // LOW, MEDIUM, HIGH - likelihood of overspending

    // Anomaly detection
    private Boolean isAnomalyPredicted; // Whether model predicts anomalous behavior

    private BigDecimal anomalyScore; // Score indicating anomaliness (0-100)

    // Feature values used for prediction
    @Column(columnDefinition = "TEXT")
    private String inputFeatures; // JSON with features used for prediction

    // Seasonal and trend analysis
    @Column(length = 50)
    private String seasonalPattern; // PEAK, NORMAL, LOW - seasonal classification

    private BigDecimal trendDeviation; // How much deviates from trend

    // Recommendation based on prediction
    @Column(columnDefinition = "TEXT")
    private String suggestedActions; // JSON array of recommended actions

    // Validation
    @NonNull
    @Column(length = 50)
    @Builder.Default
    private String predictionStatus = "PENDING"; // PENDING, VALIDATED, INACCURATE

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime validatedAt; // When actual expense was recorded and prediction validated
}
