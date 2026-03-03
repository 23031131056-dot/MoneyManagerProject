package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsightsDTO {
    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal totalBalance;
    private BigDecimal savingsRate; // Percentage
    private Map<String, BigDecimal> categoryBreakdown; // Category name -> amount
    private List<String> topSpendingCategories;
    private List<String> insights; // Text insights
    private List<AIRecommendationDTO> recommendations;
    private List<AlertDTO> recentAlerts;
    private Map<String, Object> trends; // Trend data
}
