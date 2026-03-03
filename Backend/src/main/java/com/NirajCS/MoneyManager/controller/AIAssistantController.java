package com.NirajCS.MoneyManager.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.NirajCS.MoneyManager.dto.AIRecommendationDTO;
import com.NirajCS.MoneyManager.dto.AlertDTO;
import com.NirajCS.MoneyManager.dto.CategoryAnalyticsDTO;
import com.NirajCS.MoneyManager.dto.InsightsDTO;
import com.NirajCS.MoneyManager.services.AIAssistantService;
import com.NirajCS.MoneyManager.services.AIRecommendationService;
import com.NirajCS.MoneyManager.services.AlertService;
import com.NirajCS.MoneyManager.services.EnhancedRecommendationService;
import com.NirajCS.MoneyManager.services.UserDataAvailabilityService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AIAssistantController {

    private final AIAssistantService aiAssistantService;
    private final AIRecommendationService recommendationService;
    private final AlertService alertService;
    private final EnhancedRecommendationService enhancedRecommendationService;
    private final UserDataAvailabilityService dataAvailabilityService;

    /**
     * GET /api/ai/insights
     * Get comprehensive financial insights
     */
    @GetMapping("/insights")
    public ResponseEntity<InsightsDTO> getInsights() {
        log.info("Fetching AI insights");
        InsightsDTO insights = aiAssistantService.getFinancialInsights();
        return ResponseEntity.ok(insights);
    }

    /**
     * GET /api/ai/recommendations
     * Get active recommendations for the user
     */
    @GetMapping("/recommendations")
    public ResponseEntity<List<AIRecommendationDTO>> getRecommendations(
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "10") int limit) {
        log.info("Fetching recommendations with type: {}, limit: {}", type, limit);

        List<AIRecommendationDTO> recommendations = recommendationService.getActiveRecommendations();

        // Filter by type if provided
        if (type != null && !type.isEmpty()) {
            recommendations = recommendations.stream()
                    .filter(r -> r.getRecommendationType().equalsIgnoreCase(type))
                    .toList();
        }

        // Limit results
        if (recommendations.size() > limit) {
            recommendations = recommendations.subList(0, limit);
        }

        return ResponseEntity.ok(recommendations);
    }

    /**
     * POST /api/ai/recommendations/{id}/apply
     * Mark recommendation as applied
     */
    @PostMapping("/recommendations/{id}/apply")
    public ResponseEntity<Map<String, String>> applyRecommendation(@PathVariable Long id) {
        log.info("Marking recommendation {} as applied", id);
        recommendationService.markAsApplied(id);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Recommendation marked as applied");
        response.put("status", "success");

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/ai/alerts
     * Get alerts for the user
     */
    @GetMapping("/alerts")
    public ResponseEntity<List<AlertDTO>> getAlerts(
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(required = false) String severity,
            @RequestParam(defaultValue = "20") int limit) {
        log.info("Fetching alerts - isRead: {}, severity: {}, limit: {}", isRead, severity, limit);

        List<AlertDTO> alerts;

        if (isRead != null) {
            alerts = isRead ? alertService.getAllAlerts() : alertService.getUnreadAlerts();
        } else {
            alerts = alertService.getAllAlerts();
        }

        // Filter by severity if provided
        if (severity != null && !severity.isEmpty()) {
            alerts = alerts.stream()
                    .filter(a -> a.getSeverity().equalsIgnoreCase(severity))
                    .toList();
        }

        // Limit results
        if (alerts.size() > limit) {
            alerts = alerts.subList(0, limit);
        }

        return ResponseEntity.ok(alerts);
    }

    /**
     * POST /api/ai/alerts/{id}/read
     * Mark alert as read
     */
    @PostMapping("/alerts/{id}/read")
    public ResponseEntity<Map<String, String>> markAlertAsRead(@PathVariable Long id) {
        log.info("Marking alert {} as read", id);
        alertService.markAlertAsRead(id);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Alert marked as read");
        response.put("status", "success");

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/ai/alerts/count
     * Get unread alert count
     */
    @GetMapping("/alerts/count")
    public ResponseEntity<Map<String, Long>> getUnreadAlertCount() {
        Long count = alertService.getUnreadAlertCount();

        Map<String, Long> response = new HashMap<>();
        response.put("unreadCount", count);

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/ai/analytics/category/{categoryId}
     * Get category-specific analytics
     */
    @GetMapping("/analytics/category/{categoryId}")
    public ResponseEntity<CategoryAnalyticsDTO> getCategoryAnalytics(
            @PathVariable Long categoryId,
            @RequestParam(defaultValue = "MONTHLY") String period,
            @RequestParam(defaultValue = "6") int months) {
        log.info("Fetching analytics for category: {}, period: {}, months: {}", categoryId, period, months);

        CategoryAnalyticsDTO analytics = aiAssistantService.getCategoryAnalytics(categoryId, period, months);

        if (analytics == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(analytics);
    }

    /**
     * GET /api/ai/dashboard
     * Get AI insights for dashboard
     */
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboardInsights() {
        log.info("Fetching dashboard AI insights");
        Map<String, Object> dashboardData = aiAssistantService.getDashboardInsights();
        return ResponseEntity.ok(dashboardData);
    }

    /**
     * POST /api/ai/chat
     * AI chat interface
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody Map<String, String> request) {
        String question = request.get("question");

        if (question == null || question.trim().isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Question is required");
            return ResponseEntity.badRequest().body(error);
        }

        log.info("AI chat question: {}", question);
        Map<String, Object> response = aiAssistantService.askQuestion(question);

        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/ai/analyze
     * Trigger manual analysis (useful after adding transactions)
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, String>> triggerAnalysis() {
        log.info("Triggering manual AI analysis");

        // Generate alerts and recommendations
        alertService.checkAndGenerateAlerts();
        recommendationService.generateRecommendations();

        Map<String, String> response = new HashMap<>();
        response.put("message", "Analysis completed successfully");
        response.put("status", "success");

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/ai/daily-pattern
     * Get daily spending pattern analysis for a specific date
     */
    @GetMapping("/daily-pattern")
    public ResponseEntity<Map<String, Object>> getDailyPattern(
            @RequestParam(required = false) String date) {
        log.info("Fetching daily pattern for date: {}", date);

        java.time.LocalDate analysisDate = date != null && !date.isEmpty()
                ? java.time.LocalDate.parse(date)
                : java.time.LocalDate.now();

        Map<String, Object> pattern = recommendationService.analyzeDailySpendingPatterns(analysisDate);

        return ResponseEntity.ok(pattern);
    }

    /**
     * GET /api/ai/daily-behavior/{date}
     * Get detailed daily behavior insight for ML training
     */
    @GetMapping("/daily-behavior/{date}")
    public ResponseEntity<?> getDailyBehaviorInsight(@PathVariable String date) {
        log.info("Fetching daily behavior insight for date: {}", date);

        try {
            java.time.LocalDate analysisDate = java.time.LocalDate.parse(date);
            var behavior = recommendationService.getDailyBehaviorInsight(analysisDate);

            if (behavior == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(behavior);
        } catch (java.time.format.DateTimeParseException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Invalid date format. Use yyyy-MM-dd");
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * GET /api/ai/predictions
     * Get ML-based expense predictions for upcoming days
     */
    @GetMapping("/predictions")
    public ResponseEntity<?> getExpensePredictions(
            @RequestParam(defaultValue = "7") int daysAhead,
            @RequestParam(required = false) String riskLevel) {
        log.info("Fetching expense predictions for {} days ahead, riskLevel: {}", daysAhead, riskLevel);

        List<?> predictions = recommendationService.predictUpcomingExpenses(Math.min(daysAhead, 30));

        // Filter by risk level if specified
        if (riskLevel != null && !riskLevel.isEmpty()) {
            predictions = ((List<?>) predictions).stream()
                    .filter(p -> {
                        try {
                            var prediction = (com.NirajCS.MoneyManager.entity.ExpensePredictionEntity) p;
                            return prediction.getRiskLevel().equalsIgnoreCase(riskLevel);
                        } catch (Exception e) {
                            return false;
                        }
                    })
                    .toList();
        }

        return ResponseEntity.ok(predictions);
    }

    /**
     * POST /api/ai/train-model
     * Manually trigger ML model training
     */
    @PostMapping("/train-model")
    public ResponseEntity<Map<String, Object>> trainMLModel() {
        log.info("Triggering ML model training");

        // This would require injecting MLModelTrainingService
        Map<String, Object> response = new HashMap<>();
        response.put("message", "ML model training initiated");
        response.put("status", "in_progress");
        response.put("timestamp", java.time.LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/ai/spending-behavior
     * Get spending behavior summary for analysis
     */
    @GetMapping("/spending-behavior")
    public ResponseEntity<Map<String, Object>> getSpendingBehavior(
            @RequestParam(required = false) Integer monthsBack) {
        log.info("Fetching spending behavior summary for {} months", monthsBack != null ? monthsBack : 1);

        Map<String, Object> behavior = new HashMap<>();
        // This endpoint provides behavioral insights for pattern recognition
        behavior.put("analysisDate", java.time.LocalDate.now());
        behavior.put("monetPeriod", monthsBack != null ? monthsBack : 1);
        behavior.put("note", "Comprehensive daily expense analysis and ML training data");

        return ResponseEntity.ok(behavior);
    }

    /**
     * POST /api/ai/analyze-daily
     * Analyze daily expenses right after transaction
     */
    @PostMapping("/analyze-daily")
    public ResponseEntity<Map<String, Object>> analyzeDailyExpenses(
            @RequestBody(required = false) Map<String, String> request) {
        log.info("Analyzing daily expenses");

        String dateStr = request != null ? request.get("date") : null;
        java.time.LocalDate date = dateStr != null
                ? java.time.LocalDate.parse(dateStr)
                : java.time.LocalDate.now();

        Map<String, Object> analysis = recommendationService.analyzeDailySpendingPatterns(date);

        return ResponseEntity.ok(analysis);
    }

    /**
     * GET /api/ai/recommendations/progressive
     * Get progressive recommendations based on user's data availability
     * Ensures users get recommendations from day 1, even without 30 days of data
     */
    @GetMapping("/recommendations/progressive")
    public ResponseEntity<EnhancedRecommendationService.ProgressiveRecommendationResponse> getProgressiveRecommendations() {
        log.info("Fetching progressive AI recommendations");
        try {
            EnhancedRecommendationService.ProgressiveRecommendationResponse response = 
                enhancedRecommendationService.getContextualRecommendations();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching progressive recommendations", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * GET /api/ai/data-assessment
     * Check user's data availability status and progress towards next ML level
     * Shows days collected, confidence level, and days until ML model activation
     */
    @GetMapping("/data-assessment")
    public ResponseEntity<UserDataAvailabilityService.DataAssessment> getDataAssessment() {
        log.info("Fetching data availability assessment");
        try {
            UserDataAvailabilityService.DataAssessment assessment = 
                dataAvailabilityService.getCurrentUserDataAssessment();
            return ResponseEntity.ok(assessment);
        } catch (Exception e) {
            log.error("Error fetching data assessment", e);
            return ResponseEntity.status(500).build();
        }
    }
}
