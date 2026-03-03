package com.NirajCS.MoneyManager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAIPreferencesDTO {
    private Long id;
    private Long profileId;
    private Boolean enableAlerts;
    private String alertFrequency;
    private String categoryBudgets;
    private String spendingGoals;
    private String preferredAlertChannels;
}
