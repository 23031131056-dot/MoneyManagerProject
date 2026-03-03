package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIRecommendationDTO {
    private Long id;
    private Long profileId;
    private String recommendationType;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String description;
    private String actionItems;
    private BigDecimal potentialSavings;
    private Integer priority;
    private Boolean isApplied;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
}
