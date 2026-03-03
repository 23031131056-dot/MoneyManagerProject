package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.dto.AlertDTO;
import com.NirajCS.MoneyManager.entity.AlertEntity;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.AlertRepository;
import com.NirajCS.MoneyManager.repository.CategoryRepository;
import com.google.gson.Gson;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

        private final AlertRepository alertRepository;
        private final AnalyticsService analyticsService;
        private final ProfileServices profileServices;
        private final CategoryRepository categoryRepository;
        private final Gson gson = new Gson();

        /**
         * Check and generate alerts for current user
         */
        public List<AlertDTO> checkAndGenerateAlerts() {
                ProfileEntity profile = profileServices.getCurrentProfile();

                // Detect anomalies
                List<Map<String, Object>> anomalies = analyticsService.detectSpendingAnomalies();

                // Generate alerts for each anomaly
                for (Map<String, Object> anomaly : anomalies) {
                        createOverspendingAlert(
                                        profile,
                                        (Long) anomaly.get("categoryId"),
                                        (BigDecimal) anomaly.get("currentAmount"),
                                        (BigDecimal) anomaly.get("averageAmount"),
                                        (BigDecimal) anomaly.get("percentageChange"));
                }

                return getUnreadAlerts();
        }

        /**
         * Create overspending alert
         */
        public AlertDTO createOverspendingAlert(ProfileEntity profile, Long categoryId,
                        BigDecimal currentAmount, BigDecimal averageAmount,
                        BigDecimal percentageChange) {
                CategoryEntity category = categoryRepository.findById(categoryId).orElse(null);

                if (category == null) {
                        return null;
                }

                String severity = determineSeverity(percentageChange);
                String title = String.format("⚠️ High %s Spending Alert", category.getName());
                String message = String.format(
                                "Your %s spending this month (₹%.2f) is %.0f%% higher than your average (₹%.2f). " +
                                                "Consider reviewing your expenses in this category to stay on budget.",
                                category.getName(), currentAmount, percentageChange, averageAmount);

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("currentAmount", currentAmount);
                metadata.put("averageAmount", averageAmount);
                metadata.put("percentageChange", percentageChange);
                metadata.put("difference", currentAmount.subtract(averageAmount));

                AlertEntity entity = AlertEntity.builder()
                                .profile(profile)
                                .alertType("OVERSPENDING")
                                .category(category)
                                .title(title)
                                .message(message)
                                .severity(severity)
                                .isRead(false)
                                .metadata(gson.toJson(metadata))
                                .build();

                AlertEntity saved = alertRepository.save(entity);
                log.info("Created overspending alert for user {} in category {}", profile.getId(), category.getName());

                return convertToDTO(saved);
        }

        /**
         * Create budget warning alert
         */
        public AlertDTO createBudgetWarning(ProfileEntity profile, Long categoryId,
                        BigDecimal spent, BigDecimal budget) {
                CategoryEntity category = categoryRepository.findById(categoryId).orElse(null);

                if (category == null) {
                        return null;
                }

                BigDecimal percentageUsed = spent.divide(budget, 4, java.math.RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100));

                String title = String.format("Budget Alert: %s", category.getName());
                String message = String.format(
                                "You've used %.0f%% of your %s budget (₹%.2f of ₹%.2f). " +
                                                "You have ₹%.2f remaining for this month.",
                                percentageUsed, category.getName(), spent, budget, budget.subtract(spent));

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("spent", spent);
                metadata.put("budget", budget);
                metadata.put("remaining", budget.subtract(spent));
                metadata.put("percentageUsed", percentageUsed);

                String severity = percentageUsed.compareTo(BigDecimal.valueOf(90)) >= 0 ? "HIGH"
                                : percentageUsed.compareTo(BigDecimal.valueOf(75)) >= 0 ? "MEDIUM" : "LOW";

                AlertEntity entity = AlertEntity.builder()
                                .profile(profile)
                                .alertType("BUDGET_WARNING")
                                .category(category)
                                .title(title)
                                .message(message)
                                .severity(severity)
                                .isRead(false)
                                .metadata(gson.toJson(metadata))
                                .build();

                AlertEntity saved = alertRepository.save(entity);
                return convertToDTO(saved);
        }

        /**
         * Create savings opportunity alert
         */
        public AlertDTO createSavingsOpportunityAlert(ProfileEntity profile, BigDecimal potentialSavings) {
                String title = "💰 Savings Opportunity Detected";
                String message = String.format(
                                "Based on your spending patterns, you could save an additional ₹%.2f per month " +
                                                "by optimizing your expenses. Check your recommendations for details.",
                                potentialSavings);

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("potentialSavings", potentialSavings);

                AlertEntity entity = AlertEntity.builder()
                                .profile(profile)
                                .alertType("SAVINGS_OPPORTUNITY")
                                .category(null)
                                .title(title)
                                .message(message)
                                .severity("LOW")
                                .isRead(false)
                                .metadata(gson.toJson(metadata))
                                .build();

                AlertEntity saved = alertRepository.save(entity);
                return convertToDTO(saved);
        }

        /**
         * Determine alert severity based on percentage change
         */
        private String determineSeverity(BigDecimal percentageChange) {
                if (percentageChange.compareTo(BigDecimal.valueOf(100)) >= 0) {
                        return "HIGH";
                } else if (percentageChange.compareTo(BigDecimal.valueOf(75)) >= 0) {
                        return "MEDIUM";
                } else {
                        return "LOW";
                }
        }

        /**
         * Get unread alerts for current user
         */
        public List<AlertDTO> getUnreadAlerts() {
                ProfileEntity profile = profileServices.getCurrentProfile();
                List<AlertEntity> entities = alertRepository.findByProfileIdAndIsReadOrderByCreatedAtDesc(
                                profile.getId(), false);

                return entities.stream()
                                .map(this::convertToDTO)
                                .toList();
        }

        /**
         * Get all alerts for current user
         */
        public List<AlertDTO> getAllAlerts() {
                ProfileEntity profile = profileServices.getCurrentProfile();
                List<AlertEntity> entities = alertRepository.findByProfileIdOrderByCreatedAtDesc(profile.getId());

                return entities.stream()
                                .map(this::convertToDTO)
                                .toList();
        }

        /**
         * Mark alert as read
         */
        public void markAlertAsRead(Long alertId) {
                AlertEntity entity = alertRepository.findById(alertId)
                                .orElseThrow(() -> new RuntimeException("Alert not found"));

                entity.setIsRead(true);
                alertRepository.save(entity);
        }

        /**
         * Get unread alert count
         */
        public Long getUnreadAlertCount() {
                ProfileEntity profile = profileServices.getCurrentProfile();
                return alertRepository.countByProfileIdAndIsRead(profile.getId(), false);
        }

        /**
         * Convert entity to DTO
         */
        private AlertDTO convertToDTO(AlertEntity entity) {
                return AlertDTO.builder()
                                .id(entity.getId())
                                .profileId(entity.getProfile().getId())
                                .alertType(entity.getAlertType())
                                .categoryId(entity.getCategory() != null ? entity.getCategory().getId() : null)
                                .categoryName(entity.getCategory() != null ? entity.getCategory().getName() : null)
                                .title(entity.getTitle())
                                .message(entity.getMessage())
                                .severity(entity.getSeverity())
                                .isRead(entity.getIsRead())
                                .metadata(entity.getMetadata())
                                .createdAt(entity.getCreatedAt())
                                .build();
        }

        // ==================== ANOMALY DETECTION METHODS ====================

        /**
         * Detect category-specific anomalies
         */
        public List<com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO> detectCategoryAnomalies() {
                ProfileEntity profile = profileServices.getCurrentProfile();
                log.info("Detecting category anomalies for user: {}", profile.getId());

                List<com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO> anomalies = new ArrayList<>();

                // Get current month spending
                java.time.LocalDate startOfMonth = java.time.LocalDate.now().withDayOfMonth(1);
                java.time.LocalDate today = java.time.LocalDate.now();

                List<com.NirajCS.MoneyManager.entity.ExpenseEntity> currentMonthExpenses = new java.util.ArrayList<>(); // Would
                                                                                                                        // use
                                                                                                                        // expenseRepository
                                                                                                                        // here

                // Get all categories
                List<CategoryEntity> categories = categoryRepository.findByProfileId(profile.getId());

                for (CategoryEntity category : categories) {
                        com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO anomaly = detectCategoryAnomaly(category,
                                        startOfMonth, today);
                        if (anomaly != null) {
                                anomalies.add(anomaly);

                                // Create alert for this anomaly
                                alertUnusualCategorySpending(category.getName(), anomaly.getCurrentSpending());
                        }
                }

                return anomalies;
        }

        /**
         * Detect anomaly for a specific category
         */
        private com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO detectCategoryAnomaly(
                        CategoryEntity category, java.time.LocalDate startDate, java.time.LocalDate endDate) {

                // This would use actual expense data
                // For now, returning null (to be implemented with expense repository)
                return null;
        }

        /**
         * Alert on unusual category spending
         */
        public void alertUnusualCategorySpending(String categoryName, BigDecimal amount) {
                ProfileEntity profile = profileServices.getCurrentProfile();
                CategoryEntity category = categoryRepository.findByProfileIdAndName(profile.getId(), categoryName)
                                .orElse(null);

                if (category == null) {
                        return;
                }

                // Calculate threshold (would use historical data)
                BigDecimal threshold = calculateAnomalyThreshold(categoryName);
                BigDecimal variance = amount.subtract(threshold)
                                .divide(threshold, 4, java.math.RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100));

                String severity = determineAnomalySeverity(2.5); // Example: 2.5 standard deviations

                String title = String.format("🚨 Unusual %s Spending Detected", categoryName);
                String message = String.format(
                                "Your %s spending (₹%.2f) is significantly higher than normal (₹%.2f). " +
                                                "This is %.0f%% above your average.",
                                categoryName, amount, threshold, variance);

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("anomalyType", "SPENDING_SPIKE");
                metadata.put("expectedAmount", threshold);
                metadata.put("actualAmount", amount);
                metadata.put("variance", variance);

                AlertEntity entity = AlertEntity.builder()
                                .profile(profile)
                                .alertType("UNUSUAL_PATTERN")
                                .category(category)
                                .title(title)
                                .message(message)
                                .severity(severity)
                                .isRead(false)
                                .metadata(gson.toJson(metadata))
                                .anomalyType("SPENDING_SPIKE")
                                .expectedAmount(threshold)
                                .actualAmount(amount)
                                .variance(variance)
                                .standardDeviations(2.5)
                                .build();

                alertRepository.save(entity);
                log.info("Created anomaly alert for category: {}", categoryName);
        }

        /**
         * Get recent anomalies
         */
        public List<com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO> getRecentAnomalies(int days) {
                ProfileEntity profile = profileServices.getCurrentProfile();
                java.time.LocalDateTime cutoffDate = java.time.LocalDateTime.now().minusDays(days);

                List<AlertEntity> anomalyAlerts = alertRepository.findByProfileIdAndAlertTypeAndCreatedAtAfter(
                                profile.getId(), "UNUSUAL_PATTERN", cutoffDate);

                return anomalyAlerts.stream()
                                .map(this::convertToAnomalyDTO)
                                .toList();
        }

        /**
         * Calculate anomaly threshold for a category
         */
        private BigDecimal calculateAnomalyThreshold(String categoryName) {
                // This would calculate based on historical data
                // For now, returning a placeholder
                return BigDecimal.valueOf(1000);
        }

        /**
         * Determine anomaly severity based on standard deviations
         */
        private String determineAnomalySeverity(Double standardDeviations) {
                if (standardDeviations >= 3.0) {
                        return "HIGH";
                } else if (standardDeviations >= 2.5) {
                        return "MEDIUM";
                } else {
                        return "LOW";
                }
        }

        /**
         * Convert alert entity to anomaly DTO
         */
        private com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO convertToAnomalyDTO(AlertEntity entity) {
                return com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO.builder()
                                .category(entity.getCategory() != null ? entity.getCategory().getName() : "Unknown")
                                .anomalyType(entity.getAnomalyType())
                                .normalSpending(entity.getExpectedAmount())
                                .currentSpending(entity.getActualAmount())
                                .variance(entity.getVariance())
                                .standardDeviations(entity.getStandardDeviations())
                                .severity(entity.getSeverity())
                                .message(entity.getMessage())
                                .detectedDate(entity.getCreatedAt().toLocalDate())
                                .period("this month")
                                .build();
        }
}
