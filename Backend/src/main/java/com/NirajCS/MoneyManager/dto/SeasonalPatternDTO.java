package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for seasonal spending patterns
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SeasonalPatternDTO {

    private String seasonName;
    private String seasonType; // FESTIVAL, HOLIDAY, MONTH_END, SALARY_DAY
    private LocalDate nextOccurrence;
    private Integer daysUntil;

    private BigDecimal predictedSpending;
    private BigDecimal averageHistoricalSpending;
    private BigDecimal peakSpending;

    private String topCategory;
    private BigDecimal categorySpending;

    private Integer occurrenceCount;
    private String trend; // INCREASING, DECREASING, STABLE
}
