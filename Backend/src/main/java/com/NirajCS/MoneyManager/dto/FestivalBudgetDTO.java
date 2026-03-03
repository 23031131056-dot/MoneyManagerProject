package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for festival budget recommendations
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FestivalBudgetDTO {

    private String festivalName;
    private LocalDate date;
    private Integer daysUntil;

    private BigDecimal suggestedBudget;
    private BigDecimal lastYearSpending;
    private BigDecimal averageSpending;

    private String preparationAdvice;
    private List<String> topCategories;
    private List<BigDecimal> categoryBudgets;

    private String spendingTrend; // INCREASING, DECREASING, STABLE
}
