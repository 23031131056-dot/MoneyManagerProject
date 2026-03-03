package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for seasonal insights and analysis
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SeasonalInsightDTO {

    private String insightType; // FESTIVAL_ALERT, SPENDING_PATTERN, BUDGET_WARNING
    private String title;
    private String message;

    private String seasonName;
    private BigDecimal amount;
    private String comparisonPeriod; // "last year", "average"

    private String priority; // HIGH, MEDIUM, LOW
    private List<String> actionableSteps;
}
