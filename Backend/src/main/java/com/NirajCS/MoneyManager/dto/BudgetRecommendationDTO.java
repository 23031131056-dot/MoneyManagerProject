package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for budget recommendations
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BudgetRecommendationDTO {

    private Long id;
    private String category;
    private BigDecimal recommendedBudget;
    private BigDecimal currentSpending;
    private BigDecimal variance;
    private BigDecimal potentialSavings;

    private String recommendationType; // REDUCE, INCREASE, MAINTAIN
    private String status; // OVER_BUDGET, UNDER_BUDGET, ON_TRACK
    private String recommendation; // Human-readable recommendation
    private String reason;

    private Integer priority; // 1-5
    private Boolean applied;
}
