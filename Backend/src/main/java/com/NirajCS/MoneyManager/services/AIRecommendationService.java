package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.dto.AIRecommendationDTO;
import com.NirajCS.MoneyManager.entity.AIRecommendationEntity;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.ExpensePredictionEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.NirajCS.MoneyManager.repository.AIRecommendationRepository;
import com.NirajCS.MoneyManager.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIRecommendationService {

    private final AIRecommendationRepository recommendationRepository;
    private final AnalyticsService analyticsService;
    private final ProfileServices profileServices;
    private final ExpenseServices expenseServices;
    private final IncomeServices incomeServices;
    private final CategoryRepository categoryRepository;
    private final DailyExpensePatternAnalysisService dailyPatternAnalysisService;
    private final PredictiveRecommendationService predictiveRecommendationService;
    private final MLModelTrainingService mlModelTrainingService;

    /**
     * Generate personalized recommendations for current user
     */
    public List<AIRecommendationDTO> generateRecommendations() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<AIRecommendationDTO> recommendations = new ArrayList<>();

        // Analyze spending patterns
        List<Map<String, Object>> anomalies = analyticsService.detectSpendingAnomalies();

        // Generate recommendations based on anomalies
        for (Map<String, Object> anomaly : anomalies) {
            AIRecommendationDTO recommendation = createOverspendingRecommendation(anomaly, profile);
            if (recommendation != null) {
                recommendations.add(recommendation);
            }
        }

        // Check for savings opportunities
        AIRecommendationDTO savingsRec = checkSavingsOpportunity(profile);
        if (savingsRec != null) {
            recommendations.add(savingsRec);
        }

        // Budget optimization suggestions
        List<AIRecommendationDTO> budgetRecs = suggestBudgetOptimizations(profile);
        recommendations.addAll(budgetRecs);

        return recommendations;
    }

    /**
     * Create recommendation for overspending in a category
     */
    private AIRecommendationDTO createOverspendingRecommendation(Map<String, Object> anomaly, ProfileEntity profile) {
        Long categoryId = (Long) anomaly.get("categoryId");
        String categoryName = (String) anomaly.get("categoryName");
        BigDecimal currentAmount = (BigDecimal) anomaly.get("currentAmount");
        BigDecimal averageAmount = (BigDecimal) anomaly.get("averageAmount");
        BigDecimal percentageChange = (BigDecimal) anomaly.get("percentageChange");

        CategoryEntity category = categoryRepository.findById(categoryId).orElse(null);

        String title = String.format("Reduce %s Spending", categoryName);
        String description = String.format(
                "Your %s expenses are %.0f%% higher than usual (₹%.2f vs ₹%.2f average). " +
                        "Consider reviewing your spending in this category.",
                categoryName, percentageChange, currentAmount, averageAmount);

        String actionItems = generateActionItems(categoryName, currentAmount, averageAmount);
        BigDecimal potentialSavings = currentAmount.subtract(averageAmount);

        // Save to database
        AIRecommendationEntity entity = AIRecommendationEntity.builder()
                .profile(profile)
                .recommendationType("REDUCE_SPENDING")
                .category(category)
                .title(title)
                .description(description)
                .actionItems(actionItems)
                .potentialSavings(potentialSavings)
                .priority(calculatePriority(percentageChange))
                .isApplied(false)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();

        AIRecommendationEntity saved = recommendationRepository.save(entity);

        return convertToDTO(saved);
    }

    /**
     * Generate action items based on category
     */
    private String generateActionItems(String categoryName, BigDecimal current, BigDecimal average) {
        List<String> actions = new ArrayList<>();

        switch (categoryName.toLowerCase()) {
            case "food":
            case "dining":
                actions.add("Plan meals in advance to reduce impulse purchases");
                actions.add("Cook at home more often instead of eating out");
                actions.add("Use grocery lists and stick to them");
                actions.add("Look for discounts and bulk buying opportunities");
                break;
            case "transport":
            case "transportation":
                actions.add("Consider carpooling or public transport");
                actions.add("Plan routes to minimize fuel consumption");
                actions.add("Combine errands to reduce trips");
                break;
            case "entertainment":
                actions.add("Look for free or low-cost entertainment options");
                actions.add("Set a monthly entertainment budget");
                actions.add("Use subscription services more efficiently");
                break;
            case "shopping":
                actions.add("Wait 24 hours before making non-essential purchases");
                actions.add("Create a shopping budget and track it");
                actions.add("Unsubscribe from promotional emails");
                break;
            default:
                actions.add(String.format("Set a monthly budget of ₹%.2f for %s", average, categoryName));
                actions.add("Track each expense in this category");
                actions.add("Review and eliminate unnecessary expenses");
        }

        return String.join("|", actions);
    }

    /**
     * Check if user has savings opportunity
     */
    private AIRecommendationDTO checkSavingsOpportunity(ProfileEntity profile) {
        BigDecimal totalIncome = incomeServices.getTotalIncomeForCurrentUser();
        BigDecimal totalExpense = expenseServices.getTotalExpenseForCurrentUser();

        if (totalIncome.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        BigDecimal savingsRate = totalIncome.subtract(totalExpense)
                .divide(totalIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        // If savings rate is less than 20%, suggest increasing savings
        if (savingsRate.compareTo(BigDecimal.valueOf(20)) < 0) {
            String title = "Increase Your Savings Rate";
            String description = String.format(
                    "Your current savings rate is %.1f%%. Financial experts recommend saving at least 20%% of your income. "
                            +
                            "You could save an additional ₹%.2f per month.",
                    savingsRate,
                    totalIncome.multiply(BigDecimal.valueOf(0.20)).subtract(totalIncome.subtract(totalExpense)));

            List<String> actions = List.of(
                    "Set up automatic transfers to savings account",
                    "Follow the 50/30/20 rule (50% needs, 30% wants, 20% savings)",
                    "Review and cut unnecessary subscriptions",
                    "Start with small savings goals and gradually increase");

            AIRecommendationEntity entity = AIRecommendationEntity.builder()
                    .profile(profile)
                    .recommendationType("INCREASE_SAVINGS")
                    .category(null)
                    .title(title)
                    .description(description)
                    .actionItems(String.join("|", actions))
                    .potentialSavings(
                            totalIncome.multiply(BigDecimal.valueOf(0.20)).subtract(totalIncome.subtract(totalExpense)))
                    .priority(4)
                    .isApplied(false)
                    .expiresAt(LocalDateTime.now().plusDays(30))
                    .build();

            AIRecommendationEntity saved = recommendationRepository.save(entity);
            return convertToDTO(saved);
        }

        return null;
    }

    /**
     * Suggest budget optimizations - NOW WITH DAILY EXPENSE ANALYSIS & ML PREDICTIONS
     */
    private List<AIRecommendationDTO> suggestBudgetOptimizations(ProfileEntity profile) {
        List<AIRecommendationDTO> recommendations = new ArrayList<>();

        // Analyze today's spending patterns
        UserBehaviorTrackingEntity todayBehavior = dailyPatternAnalysisService.analyzeDailyExpensePattern(LocalDate.now());

        // Check if today is anomalous
        if (Boolean.TRUE.equals(todayBehavior.getIsAnomalousDay())) {
            String title = "Anomalous Spending Detected Today";
            String description = String.format(
                    "Your spending pattern today (₹%.2f) is unusual compared to your normal habits. " +
                            "Spending pattern: %s. Urgency level: %d/5",
                    todayBehavior.getDailyExpense(),
                    todayBehavior.getSpendingPattern(),
                    todayBehavior.getUrgencyLevel());

            List<String> actions = new ArrayList<>();
            actions.add("Review today's transactions for unnecessary purchases");
            actions.add("Check if spending matches your planned budget");

            if (todayBehavior.getUrgencyLevel() >= 4) {
                actions.add("Consider if these are impulse purchases that could be reconsidered");
            }

            AIRecommendationEntity entity = AIRecommendationEntity.builder()
                    .profile(profile)
                    .recommendationType("DAILY_SPENDING_ANOMALY")
                    .category(null)
                    .title(title)
                    .description(description)
                    .actionItems(String.join("|", actions))
                    .potentialSavings(todayBehavior.getDailyExpense().multiply(BigDecimal.valueOf(0.15)))
                    .priority(3)
                    .isApplied(false)
                    .expiresAt(LocalDateTime.now().plusDays(1))
                    .build();

            AIRecommendationEntity saved = recommendationRepository.save(entity);
            recommendations.add(convertToDTO(saved));
        }

        // Check if user is following budget
        if (Boolean.FALSE.equals(todayBehavior.getIsFollowingBudget())) {
            BigDecimal deviation = todayBehavior.getBudgetDeviation();
            String title = "Budget Exceeded Today";
            String description = String.format(
                    "Your spending today exceeded budget by ₹%.2f (%.1f%%). " +
                            "Consider adjusting spending for the rest of the month to compensate.",
                    deviation.abs(),
                    deviation.divide(BigDecimal.valueOf(2000), 2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)));

            List<String> actions = new ArrayList<>();
            actions.add("Reduce discretionary spending for the next few days");
            actions.add("Review and postpone non-essential purchases");
            actions.add("Focus on needs rather than wants for the month");

            AIRecommendationEntity entity = AIRecommendationEntity.builder()
                    .profile(profile)
                    .recommendationType("BUDGET_EXCEEDED")
                    .category(null)
                    .title(title)
                    .description(description)
                    .actionItems(String.join("|", actions))
                    .potentialSavings(deviation.abs())
                    .priority(4)
                    .isApplied(false)
                    .expiresAt(LocalDateTime.now().plusDays(7))
                    .build();

            AIRecommendationEntity saved = recommendationRepository.save(entity);
            recommendations.add(convertToDTO(saved));
        }

        // Generate ML-based predictions for upcoming days
        if (mlModelTrainingService.needsRetraining(profile.getId())) {
            mlModelTrainingService.trainDailyExpensePredictorModel();
        }

        // Get predictive recommendations
        predictiveRecommendationService.generatePredictiveRecommendations();

        return recommendations;
    }

    /**
     * Analyze daily spending patterns and provide insights
     */
    public Map<String, Object> analyzeDailySpendingPatterns(LocalDate date) {
        return dailyPatternAnalysisService.getDailyPatternSummary(date);
    }

    /**
     * Get ML-based expenditure predictions for upcoming days
     */
    public List<ExpensePredictionEntity> predictUpcomingExpenses(int daysAhead) {
        return predictiveRecommendationService.predictUpcomingExpenses(daysAhead);
    }

    /**
     * Get comprehensive daily behavior insight for a specific date
     */
    public UserBehaviorTrackingEntity getDailyBehaviorInsight(LocalDate date) {
        return dailyPatternAnalysisService.analyzeDailyExpensePattern(date);
    }

    /**
     * Calculate priority based on severity
     */
    private Integer calculatePriority(BigDecimal percentageChange) {
        if (percentageChange.compareTo(BigDecimal.valueOf(100)) >= 0) {
            return 5; // Critical
        } else if (percentageChange.compareTo(BigDecimal.valueOf(75)) >= 0) {
            return 4; // High
        } else if (percentageChange.compareTo(BigDecimal.valueOf(50)) >= 0) {
            return 3; // Medium
        } else {
            return 2; // Low
        }
    }

    /**
     * Get active recommendations for current user
     */
    public List<AIRecommendationDTO> getActiveRecommendations() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<AIRecommendationEntity> entities = recommendationRepository
                .findActiveRecommendations(profile.getId(), LocalDateTime.now());

        return entities.stream()
                .map(this::convertToDTO)
                .toList();
    }

    /**
     * Mark recommendation as applied
     */
    public void markAsApplied(Long recommendationId) {
        AIRecommendationEntity entity = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new RuntimeException("Recommendation not found"));

        entity.setIsApplied(true);
        recommendationRepository.save(entity);
    }

    /**
     * Convert entity to DTO
     */
    private AIRecommendationDTO convertToDTO(AIRecommendationEntity entity) {
        return AIRecommendationDTO.builder()
                .id(entity.getId())
                .profileId(entity.getProfile().getId())
                .recommendationType(entity.getRecommendationType())
                .categoryId(entity.getCategory() != null ? entity.getCategory().getId() : null)
                .categoryName(entity.getCategory() != null ? entity.getCategory().getName() : null)
                .title(entity.getTitle())
                .description(entity.getDescription())
                .actionItems(entity.getActionItems())
                .potentialSavings(entity.getPotentialSavings())
                .priority(entity.getPriority())
                .isApplied(entity.getIsApplied())
                .createdAt(entity.getCreatedAt())
                .expiresAt(entity.getExpiresAt())
                .build();
    }
}
