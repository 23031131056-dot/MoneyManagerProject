package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for multi-category expense predictions
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MultiCategoryPredictionDTO {

    private Integer daysAhead;
    private BigDecimal totalPredictedExpense;
    private List<CategoryPredictionDTO> categoryPredictions;
    private LocalDate predictionDate;
    private String overallTrend; // INCREASING, DECREASING, STABLE
    private Integer totalCategoriesAnalyzed;
    private BigDecimal averageModelAccuracy;
}
