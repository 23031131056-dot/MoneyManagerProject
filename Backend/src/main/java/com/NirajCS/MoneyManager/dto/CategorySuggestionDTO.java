package com.NirajCS.MoneyManager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for category suggestions with confidence scores
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CategorySuggestionDTO {

    private Long categoryId;
    private String categoryName;
    private Double confidence; // 0.0 to 1.0
    private String reason; // Why this category was suggested
    private String matchType; // KEYWORD, MERCHANT, PATTERN, HISTORICAL

    private String matchedKeyword; // The keyword that matched (if applicable)
    private String merchantName; // The merchant that matched (if applicable)
}
