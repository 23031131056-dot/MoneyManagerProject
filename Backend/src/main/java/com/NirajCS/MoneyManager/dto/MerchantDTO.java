package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for merchant information
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MerchantDTO {

    private Long id;
    private String merchantName;
    private String merchantType;
    private String defaultCategory;
    private Long defaultCategoryId;

    private Integer totalTransactions;
    private BigDecimal totalSpent;
    private BigDecimal averageAmount;
    private LocalDate lastTransactionDate;

    private String location;
    private String spendingTrend; // INCREASING, STABLE, DECREASING
    private Integer daysSinceLastTransaction;
}
