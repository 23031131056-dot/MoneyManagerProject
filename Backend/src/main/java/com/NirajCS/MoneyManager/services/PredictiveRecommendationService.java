package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.entity.AIRecommendationEntity;
import com.NirajCS.MoneyManager.entity.ExpensePredictionEntity;
import com.NirajCS.MoneyManager.entity.MLModelMetricsEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.NirajCS.MoneyManager.repository.AIRecommendationRepository;
import com.NirajCS.MoneyManager.repository.ExpensePredictionRepository;
import com.NirajCS.MoneyManager.repository.MLModelMetricsRepository;
import com.NirajCS.MoneyManager.repository.UserBehaviorTrackingRepository;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for generating predictive recommendations based on ML models
 * Makes predictions on future spending and provides proactive recommendations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PredictiveRecommendationService {

    private final ExpensePredictionRepository expensePredictionRepository;
    private final MLModelMetricsRepository mlModelMetricsRepository;
    private final UserBehaviorTrackingRepository userBehaviorRepository;
    private final AIRecommendationRepository recommendationRepository;
    private final ProfileServices profileServices;
    // patternAnalysisService can be used for future enhancements
    private final Gson gson;

    /**
     * Predict daily expenses for upcoming days and generate recommendations
     */
    public List<ExpensePredictionEntity> predictUpcomingExpenses(int daysAhead) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        LocalDate today = LocalDate.now();
        List<ExpensePredictionEntity> predictions = new ArrayList<>();

        // Get active model
        var optionalModel = mlModelMetricsRepository.getActiveModel(profile.getId());
        if (optionalModel.isEmpty()) {
            log.warn("No active ML model for user: {}", profile.getId());
            return predictions;
        }

        MLModelMetricsEntity model = optionalModel.get();

        // Predict for each day ahead
        for (int i = 1; i <= daysAhead; i++) {
            LocalDate predictionDate = today.plusDays(i);

            // Check if prediction already exists
            var existing = expensePredictionRepository.findByProfileIdAndPredictionDate(profile.getId(),
                    predictionDate);
            if (existing.isPresent()) {
                predictions.add(existing.get());
                continue;
            }

            // Generate prediction
            ExpensePredictionEntity prediction = generateDayPrediction(profile, predictionDate, model);
            if (prediction != null) {
                predictions.add(expensePredictionRepository.save(prediction));
            }
        }

        log.info("Generated {} predictions for user: {}", predictions.size(), profile.getId());
        return predictions;
    }

    /**
     * Generate prediction for a specific day
     */
    private ExpensePredictionEntity generateDayPrediction(ProfileEntity profile, LocalDate predictionDate,
            MLModelMetricsEntity model) {
        // Get historical patterns for similar days
        int dayOfWeek = predictionDate.getDayOfWeek().getValue();

        // Get 7-day and 30-day averages
        List<UserBehaviorTrackingEntity> last30Days = userBehaviorRepository
                .getLastNDays(profile.getId(), 30);

        if (last30Days.isEmpty()) {
            return null;
        }

        // Calculate baseline prediction
        BigDecimal baseline30DayAvg = last30Days.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(last30Days.size()), 2, RoundingMode.HALF_UP);

        // Get same day of week from history
        List<UserBehaviorTrackingEntity> sameDayHistory = last30Days.stream()
                .filter(t -> t.getDayOfWeek().equals(dayOfWeek))
                .collect(Collectors.toList());

        BigDecimal dayOfWeekAdjustment = BigDecimal.ONE;
        if (!sameDayHistory.isEmpty()) {
            BigDecimal sameDayAvg = sameDayHistory.stream()
                    .map(UserBehaviorTrackingEntity::getDailyExpense)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(sameDayHistory.size()), 2, RoundingMode.HALF_UP);

            if (baseline30DayAvg.compareTo(BigDecimal.ZERO) > 0) {
                dayOfWeekAdjustment = sameDayAvg.divide(baseline30DayAvg, 4, RoundingMode.HALF_UP);
            }
        }

        // Get trend adjustment (momentum)
        List<UserBehaviorTrackingEntity> last7Days = last30Days.stream()
                .limit(7)
                .collect(Collectors.toList());

        BigDecimal trendAdjustment = calculateTrendAdjustment(last7Days);

        // Calculate predicted daily expense
        BigDecimal predictedDaily = baseline30DayAvg
                .multiply(dayOfWeekAdjustment)
                .multiply(trendAdjustment)
                .setScale(2, RoundingMode.HALF_UP);

        // Predict category distribution
        Map<String, BigDecimal> categoryPredictions = predictCategoryDistribution(profile, predictionDate,
                predictedDaily);

        // Determine Risk with Logistic Regression
        double anomalyProbability = 0;
        try {
            Map<String, Double> weights = gson.fromJson(model.getHyperparameters(),
                    new TypeToken<Map<String, Double>>() {
                    }.getType());
            double[] featureVector = buildFeatureVector(profile, predictionDate, last30Days);

            double z = 0;
            List<String> featureNames = Arrays.asList(
                    "TransactionCount", "AverageTransactionAmount", "DayOfWeek", "DayType",
                    "RollingAverage7Days", "RollingAverage30Days", "WeeklyTrend", "MonthlyTrend",
                    "UrgencyLevel", "BudgetDeviation", "TimeOfHighestSpending", "SpendingPattern");

            for (int j = 0; j < featureNames.size(); j++) {
                z += weights.getOrDefault(featureNames.get(j), 0.0) * featureVector[j];
            }
            anomalyProbability = sigmoid(z);
        } catch (Exception e) {
            log.error("Error calculating anomaly probability using Logistic Regression", e);
            // Fallback to legacy statistical method
            anomalyProbability = detectAnomalyRisk(profile, predictedDaily, last30Days) ? 0.7 : 0.2;
        }

        Boolean isAnomalousRisk = anomalyProbability >= 0.5;
        BigDecimal anomalyScore = BigDecimal.valueOf(anomalyProbability * 100).setScale(2, RoundingMode.HALF_UP);

        // Determine risk level based on probability
        String riskLevel = anomalyProbability >= 0.8 ? "HIGH" : anomalyProbability >= 0.5 ? "MEDIUM" : "LOW";

        // Calculate confidence
        BigDecimal confidence = calculateConfidence(profile, last30Days.size());

        // Suggest actions
        List<String> suggestedActions = generateSuggestedActions(predictedDaily, categoryPredictions, last30Days);

        // Determine seasonal pattern
        String seasonalPattern = determineSeasonalPattern(predictionDate, last30Days);

        return ExpensePredictionEntity.builder()
                .profile(profile)
                .predictionDate(predictionDate)
                .predictedDailyExpense(predictedDaily)
                .categoryPredictions(gson.toJson(categoryPredictions))
                .confidence(confidence)
                .riskLevel(riskLevel)
                .isAnomalyPredicted(isAnomalousRisk)
                .anomalyScore(anomalyScore)
                .inputFeatures(gson.toJson(buildInputFeatures(profile, predictionDate, last30Days)))
                .seasonalPattern(seasonalPattern)
                .trendDeviation(trendAdjustment.subtract(BigDecimal.ONE).multiply(BigDecimal.valueOf(100)))
                .suggestedActions(gson.toJson(suggestedActions))
                .predictionStatus("PENDING")
                .build();
    }

    /**
     * Predict category-wise distribution
     */
    private Map<String, BigDecimal> predictCategoryDistribution(ProfileEntity profile, LocalDate date,
            BigDecimal totalAmount) {
        List<UserBehaviorTrackingEntity> historicalData = userBehaviorRepository
                .getLastNDays(profile.getId(), 30);

        Map<String, BigDecimal> categoryPredictions = new HashMap<>();

        for (UserBehaviorTrackingEntity data : historicalData) {
            if (data.getCategoryDistribution() != null) {
                Map<String, BigDecimal> categoryMap = gson.fromJson(data.getCategoryDistribution(),
                        new TypeToken<Map<String, BigDecimal>>() {
                        }.getType());

                for (Map.Entry<String, BigDecimal> entry : categoryMap.entrySet()) {
                    String category = entry.getKey();
                    BigDecimal amount = entry.getValue();

                    categoryPredictions.merge(category, amount, BigDecimal::add);
                }
            }
        }

        // Convert to averages and scale to predicted total
        if (!categoryPredictions.isEmpty() && totalAmount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal totalAverage = categoryPredictions.values().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(historicalData.size()), 2, RoundingMode.HALF_UP);

            BigDecimal scale = totalAverage.compareTo(BigDecimal.ZERO) > 0
                    ? totalAmount.divide(totalAverage, 4, RoundingMode.HALF_UP)
                    : BigDecimal.ONE;

            categoryPredictions.replaceAll((k, v) -> v.multiply(scale).setScale(2, RoundingMode.HALF_UP));
        }

        return categoryPredictions;
    }

    /**
     * Calculate trend adjustment
     */
    private BigDecimal calculateTrendAdjustment(List<UserBehaviorTrackingEntity> last7Days) {
        if (last7Days.size() < 2) {
            return BigDecimal.ONE;
        }

        BigDecimal newestDay = last7Days.get(0).getDailyExpense();
        BigDecimal oldestDay = last7Days.get(last7Days.size() - 1).getDailyExpense();

        if (oldestDay.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ONE;
        }

        return newestDay.divide(oldestDay, 4, RoundingMode.HALF_UP);
    }

    /**
     * Detect if day is at risk of anomalous spending
     */
    private Boolean detectAnomalyRisk(ProfileEntity profile, BigDecimal predictedAmount,
            List<UserBehaviorTrackingEntity> historical) {
        BigDecimal mean = historical.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(historical.size()), 2, RoundingMode.HALF_UP);

        BigDecimal variance = historical.stream()
                .map(t -> t.getDailyExpense().subtract(mean).multiply(t.getDailyExpense().subtract(mean)))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(historical.size()), 2, RoundingMode.HALF_UP);

        BigDecimal stdDev = new BigDecimal(Math.sqrt(variance.doubleValue())).setScale(2, RoundingMode.HALF_UP);

        // Anomaly if more than 1.5 standard deviations
        return predictedAmount.subtract(mean).abs().compareTo(stdDev.multiply(BigDecimal.valueOf(1.5))) > 0;
    }

    /**
     * Calculate anomaly score (0-100)
     */
    private BigDecimal calculateAnomalyScore(BigDecimal predictedAmount, List<UserBehaviorTrackingEntity> historical) {
        BigDecimal mean = historical.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(historical.size()), 2, RoundingMode.HALF_UP);

        if (mean.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal deviation = predictedAmount.subtract(mean).abs()
                .divide(mean, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        return deviation.min(BigDecimal.valueOf(100));
    }

    /**
     * Determine risk level
     */
    private String determineRiskLevel(BigDecimal predictedAmount, ProfileEntity profile) {
        // Use customizable threshold, default 2000
        BigDecimal dailyThreshold = BigDecimal.valueOf(2000);

        if (predictedAmount.compareTo(dailyThreshold.multiply(BigDecimal.valueOf(1.2))) > 0) {
            return "HIGH";
        } else if (predictedAmount.compareTo(dailyThreshold.multiply(BigDecimal.valueOf(1.1))) > 0) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }

    /**
     * Calculate prediction confidence
     */
    private BigDecimal calculateConfidence(ProfileEntity profile, int dataPoints) {
        // More data points = higher confidence
        BigDecimal baseConfidence = BigDecimal.valueOf(50);
        BigDecimal additionalConfidence = BigDecimal.valueOf(dataPoints)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(50));

        return baseConfidence.add(additionalConfidence).min(BigDecimal.valueOf(100));
    }

    /**
     * Generate suggested actions
     */
    private List<String> generateSuggestedActions(BigDecimal predictedAmount,
            Map<String, BigDecimal> categoryPredictions, List<UserBehaviorTrackingEntity> historical) {
        List<String> actions = new ArrayList<>();

        BigDecimal avgDaily = historical.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(historical.size()), 2, RoundingMode.HALF_UP);

        // Recommendations based on prediction
        if (predictedAmount.compareTo(avgDaily.multiply(BigDecimal.valueOf(1.3))) > 0) {
            actions.add("Expected high spending day - Plan budget carefully");
            actions.add("Consider using cash instead of cards for better control");
        }

        // Category-specific recommendations
        for (Map.Entry<String, BigDecimal> entry : categoryPredictions.entrySet()) {
            String category = entry.getKey();
            BigDecimal amount = entry.getValue();

            if (amount.compareTo(BigDecimal.valueOf(1000)) > 0) {
                switch (category.toLowerCase()) {
                    case "food":
                    case "dining":
                        actions.add("Plan meals for the day to control food expenses");
                        break;
                    case "shopping":
                        actions.add("Be cautious with impulse purchases - make a list first");
                        break;
                    case "entertainment":
                        actions.add("Review entertainment budget - look for free alternatives");
                        break;
                }
            }
        }

        return actions;
    }

    /**
     * Determine seasonal pattern
     */
    private String determineSeasonalPattern(LocalDate date, List<UserBehaviorTrackingEntity> historical) {
        // Analyze if this day/month typically has high, normal, or low spending
        BigDecimal avgDaily = historical.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(historical.size()), 2, RoundingMode.HALF_UP);

        // Simple median calculation for classification
        List<BigDecimal> amounts = historical.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .sorted()
                .collect(Collectors.toList());

        if (amounts.isEmpty()) {
            return "NORMAL";
        }

        BigDecimal quarterile = amounts.get(amounts.size() / 4);
        BigDecimal threeQuartile = amounts.get(3 * amounts.size() / 4);

        if (avgDaily.compareTo(threeQuartile) > 0) {
            return "PEAK";
        } else if (avgDaily.compareTo(quarterile) < 0) {
            return "LOW";
        } else {
            return "NORMAL";
        }
    }

    /**
     * Build input features vector for prediction
     */
    private double[] buildFeatureVector(ProfileEntity profile, LocalDate date,
            List<UserBehaviorTrackingEntity> last30Days) {
        double[] features = new double[12];

        // Approximation of features for future date
        features[0] = last30Days.stream()
                .mapToDouble(t -> t.getTransactionCount() != null ? t.getTransactionCount() : 0).average().orElse(1.0);
        features[1] = last30Days.stream().mapToDouble(
                t -> t.getAverageTransactionAmount() != null ? t.getAverageTransactionAmount().doubleValue() : 0)
                .average().orElse(0.0);
        features[2] = date.getDayOfWeek().getValue();
        features[3] = (date.getDayOfWeek().getValue() >= 6) ? 1.0 : 0.0;

        BigDecimal avg7 = last30Days.stream().limit(7).map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(Math.max(1, Math.min(7, last30Days.size()))), 2, RoundingMode.HALF_UP);
        BigDecimal avg30 = last30Days.stream().map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(Math.max(1, last30Days.size())), 2, RoundingMode.HALF_UP);

        features[4] = avg7.doubleValue();
        features[5] = avg30.doubleValue();
        features[6] = calculateTrendAdjustment(last30Days.stream().limit(7).collect(Collectors.toList())).doubleValue();
        features[7] = calculateTrendAdjustment(last30Days).doubleValue();
        features[8] = 3.0; // Default Urgency
        features[9] = 0.0; // Default Budget Deviation

        // Approximating categorical based on date/history
        features[10] = 1.0; // AFTERNOON
        features[11] = 0.0; // NORMAL

        return features;
    }

    private double sigmoid(double z) {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    /**
     * Build input features for prediction metadata
     */
    private Map<String, Object> buildInputFeatures(ProfileEntity profile, LocalDate date,
            List<UserBehaviorTrackingEntity> last30Days) {
        Map<String, Object> features = new HashMap<>();
        double[] vector = buildFeatureVector(profile, date, last30Days);
        features.put("featureVector", vector);
        features.put("date", date.toString());
        return features;
    }

    /**
     * Generate recommendations based on predictions
     */
    public void generatePredictiveRecommendations() {
        ProfileEntity profile = profileServices.getCurrentProfile();

        // Get recent predictions
        List<ExpensePredictionEntity> recentPredictions = expensePredictionRepository
                .getRecentPredictions(profile.getId(), 7);

        for (ExpensePredictionEntity prediction : recentPredictions) {
            if (prediction.getIsAnomalyPredicted() && prediction.getRiskLevel().equals("HIGH")) {
                // Generate alert/recommendation for high-risk days
                String title = "High Spending Predicted for " + prediction.getPredictionDate();
                String description = String.format(
                        "Our AI predicts you'll spend approximately ₹%.2f on %s, which is higher than your average. " +
                                "This is labeled as a %s risk day. Consider reviewing your plans.",
                        prediction.getPredictedDailyExpense(),
                        prediction.getPredictionDate(),
                        prediction.getRiskLevel().toLowerCase());

                List<String> actions = gson.fromJson(prediction.getSuggestedActions(),
                        new TypeToken<List<String>>() {
                        }.getType());

                AIRecommendationEntity recommendation = AIRecommendationEntity.builder()
                        .profile(profile)
                        .recommendationType("PREDICTIVE_SPENDING_ALERT")
                        .category(null)
                        .title(title)
                        .description(description)
                        .actionItems(String.join("|", actions))
                        .potentialSavings(prediction.getPredictedDailyExpense().multiply(BigDecimal.valueOf(0.1)))
                        .priority(prediction.getRiskLevel().equals("HIGH") ? 5 : 3)
                        .isApplied(false)
                        .expiresAt(LocalDateTime.now().plusDays(7))
                        .build();

                recommendationRepository.save(recommendation);
            }
        }
    }
}
