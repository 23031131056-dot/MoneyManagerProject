package com.NirajCS.MoneyManager.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertDTO {
    private Long id;
    private Long profileId;
    private String alertType;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String message;
    private String severity;
    private Boolean isRead;
    private String metadata;
    private LocalDateTime createdAt;
}
