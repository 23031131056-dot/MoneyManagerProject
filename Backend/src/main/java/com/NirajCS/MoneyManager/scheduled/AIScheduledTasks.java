package com.NirajCS.MoneyManager.scheduled;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.NirajCS.MoneyManager.services.AlertService;
import com.NirajCS.MoneyManager.services.AIRecommendationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class AIScheduledTasks {

    private final AlertService alertService;
    private final AIRecommendationService recommendationService;

    /**
     * Daily morning insights - runs at 8 AM every day
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void generateDailyInsights() {
        log.info("Running daily AI insights generation");
        try {
            alertService.checkAndGenerateAlerts();
            log.info("Daily insights generation completed");
        } catch (Exception e) {
            log.error("Error generating daily insights", e);
        }
    }

    /**
     * Daily spending summary - runs at 8 PM every day
     */
    @Scheduled(cron = "0 0 20 * * ?")
    public void generateDailySummary() {
        log.info("Running daily spending summary");
        try {
            alertService.checkAndGenerateAlerts();
            recommendationService.generateRecommendations();
            log.info("Daily summary generation completed");
        } catch (Exception e) {
            log.error("Error generating daily summary", e);
        }
    }

    /**
     * Weekly report - runs every Monday at 9 AM
     */
    @Scheduled(cron = "0 0 9 * * MON")
    public void generateWeeklyReport() {
        log.info("Running weekly AI report generation");
        try {
            recommendationService.generateRecommendations();
            log.info("Weekly report generation completed");
        } catch (Exception e) {
            log.error("Error generating weekly report", e);
        }
    }
}
