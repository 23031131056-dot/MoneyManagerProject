package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryAnalyticsDTO {
    private Long categoryId;
    private String categoryName;
    private String period;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal totalAmount;
    private Integer transactionCount;
    private BigDecimal averageTransaction;
    private BigDecimal comparisonToPrevious;
    private String trend; // INCREASING, DECREASING, STABLE
    private BigDecimal percentageOfTotal;
}
