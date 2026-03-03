package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for category-specific expense predictions
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CategoryPredictionDTO {

    private String categoryName;
    private String categoryIcon;
    private BigDecimal predictedAmount;
    private BigDecimal confidenceInterval; // ±value
    private Integer daysAhead;
    private String spendingFrequency; // DAILY, WEEKLY, MONTHLY, OCCASIONAL
    private BigDecimal averageHistoricalSpending;
    private String trend; // INCREASING, DECREASING, STABLE
    private LocalDate predictionDate;
    private BigDecimal modelAccuracy; // Percentage
}
