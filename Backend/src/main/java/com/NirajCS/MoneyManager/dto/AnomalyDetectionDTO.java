package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for anomaly detection results
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AnomalyDetectionDTO {

    private String category;
    private String anomalyType; // SPENDING_SPIKE, UNUSUAL_MERCHANT, FREQUENCY_CHANGE

    private BigDecimal normalSpending;
    private BigDecimal currentSpending;
    private BigDecimal variance;
    private Double standardDeviations;

    private String severity; // LOW, MEDIUM, HIGH
    private String message;
    private String recommendation;

    private LocalDate detectedDate;
    private String period; // "this week", "this month"
}
