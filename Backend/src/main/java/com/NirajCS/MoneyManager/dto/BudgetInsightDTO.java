package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for budget insights
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BudgetInsightDTO {

    private String insightType; // OVERSPENDING, UNDERSPENDING, OPTIMAL, WARNING
    private String category;
    private String title;
    private String message;

    private BigDecimal amount;
    private BigDecimal threshold;
    private String comparisonPeriod; // "this month", "last month"

    private String severity; // HIGH, MEDIUM, LOW
    private String actionable; // What user should do
}
