package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for budget adjustment suggestions
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BudgetAdjustmentDTO {

    private String category;
    private String adjustmentType; // REDUCE, INCREASE
    private BigDecimal currentAmount;
    private BigDecimal suggestedAmount;
    private BigDecimal adjustmentAmount;
    private Double adjustmentPercentage;

    private String reason;
    private String impact; // "Save ₹2,000/month"
    private Integer priority;
}
