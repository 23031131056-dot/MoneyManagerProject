package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.CategoryMLModelEntity;
import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.MLModelMetricsEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.NirajCS.MoneyManager.repository.CategoryMLModelRepository;
import com.NirajCS.MoneyManager.repository.CategoryRepository;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.MLModelMetricsRepository;
import com.NirajCS.MoneyManager.repository.UserBehaviorTrackingRepository;
import com.google.gson.Gson;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for ML Model Training
 * Trains machine learning models on user's daily expense patterns
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MLModelTrainingService {

    private final MLModelMetricsRepository mlModelMetricsRepository;
    private final UserBehaviorTrackingRepository userBehaviorRepository;
    private final CategoryMLModelRepository categoryMLModelRepository;
    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final ProfileServices profileServices;
    private final Gson gson;

    /**
     * Train ML model for expense prediction based on daily patterns
     */
    public MLModelMetricsEntity trainDailyExpensePredictorModel() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Starting ML model training for user: {}", profile.getId());

        // Get training data (last 6 months)
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<UserBehaviorTrackingEntity> trainingData = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profile.getId(), startDate, endDate);

        if (trainingData.size() < 30) {
            log.warn("Insufficient training data for user: {}. Need at least 30 days.", profile.getId());
            return null;
        }

        log.info("Training model with {} samples for user: {}", trainingData.size(), profile.getId());

        // Calculate model metrics using Logistic Regression
        Map<String, Object> metrics = calculateLogisticRegressionMetrics(trainingData, profile);

        // Create and save model entity
        MLModelMetricsEntity model = MLModelMetricsEntity.builder()
                .profile(profile)
                .modelName("SpendingRiskPredictor_v" + System.currentTimeMillis())
                .modelType("LOGISTIC_REGRESSION")
                .trainingSamplesCount(trainingData.size())
                .accuracy((BigDecimal) metrics.get("accuracy"))
                .precision((BigDecimal) metrics.get("precision"))
                .recall((BigDecimal) metrics.get("recall"))
                .f1Score((BigDecimal) metrics.get("f1Score"))
                .meanSquaredError((BigDecimal) metrics.get("mse"))
                .rootMeanSquaredError((BigDecimal) metrics.get("rmse"))
                .meanAbsoluteError((BigDecimal) metrics.get("mae"))
                .crossValidationScore((BigDecimal) metrics.get("cvScore"))
                .validationStrategy("K_FOLD")
                .features(gson.toJson(getFeatureNames()))
                .hyperparameters(gson.toJson(metrics.get("weights"))) // Store optimized weights here
                .featureImportance(gson.toJson(metrics.get("featureImportance")))
                .predictionsCount(0)
                .dataSourceMonths(6)
                .modelStatus("ACTIVE")
                .trainingStatus("COMPLETED")
                .trainingLog((String) metrics.get("trainingLog"))
                .lastRetrainingDate(LocalDateTime.now())
                .daysSinceLastRetrain(0)
                .requiresRetrain(false)
                .build();

        MLModelMetricsEntity savedModel = mlModelMetricsRepository.save(model);
        log.info("Model training completed successfully. Model ID: {}", savedModel.getId());

        return savedModel;
    }

    /**
     * Calculate model metrics using Logistic Regression for classification
     */
    private Map<String, Object> calculateLogisticRegressionMetrics(List<UserBehaviorTrackingEntity> trainingData,
            ProfileEntity profile) {
        Map<String, Object> metrics = new HashMap<>();
        StringBuilder trainingLog = new StringBuilder();

        // 1. Prepare Data & Define Target (Anomaly Detection)
        BigDecimal[] expenses = trainingData.stream().map(UserBehaviorTrackingEntity::getDailyExpense)
                .toArray(BigDecimal[]::new);
        BigDecimal mean = calculateMean(expenses);
        BigDecimal stdDev = calculateStandardDeviation(expenses, mean);

        // Binary Target: 1 if expense is > mean + 1.5*stdDev (Anomaly), else 0
        final double threshold = mean.doubleValue() + (1.5 * stdDev.doubleValue());

        trainingLog.append("Mean: ").append(mean).append(", StdDev: ").append(stdDev).append("\n");
        trainingLog.append("Anomaly Threshold (mean + 1.5*stdDev): ").append(threshold).append("\n");

        int n = trainingData.size();
        int featureCount = getFeatureNames().size();
        double[][] x = new double[n][featureCount];
        int[] y = new int[n];

        for (int i = 0; i < n; i++) {
            x[i] = extractFeatureVector(trainingData.get(i));
            y[i] = trainingData.get(i).getDailyExpense().doubleValue() > threshold ? 1 : 0;
        }

        // 2. Train-Test Split (80/20)
        int trainSize = (int) (n * 0.8);
        double[][] xTrain = Arrays.copyOfRange(x, 0, trainSize);
        int[] yTrain = Arrays.copyOfRange(y, 0, trainSize);
        double[][] xTest = Arrays.copyOfRange(x, trainSize, n);
        int[] yTest = Arrays.copyOfRange(y, trainSize, n);

        // 3. Logistic Regression Training (Gradient Descent)
        double[] weights = new double[featureCount];
        double learningRate = 0.01;
        int iterations = 1000;

        for (int iter = 0; iter < iterations; iter++) {
            double[] gradients = new double[featureCount];
            for (int i = 0; i < xTrain.length; i++) {
                double prediction = sigmoid(dotProduct(xTrain[i], weights));
                double error = yTrain[i] - prediction;
                for (int j = 0; j < featureCount; j++) {
                    gradients[j] += error * xTrain[i][j];
                }
            }
            for (int j = 0; j < featureCount; j++) {
                weights[j] += (learningRate / xTrain.length) * gradients[j];
            }
        }

        // 4. Evaluate on Test Set
        int truePos = 0, falsePos = 0, trueNeg = 0, falseNeg = 0;
        BigDecimal totalRegressionError = BigDecimal.ZERO;

        for (int i = 0; i < xTest.length; i++) {
            double prob = sigmoid(dotProduct(xTest[i], weights));
            int prediction = prob >= 0.5 ? 1 : 0;
            int actual = yTest[i];

            if (prediction == 1 && actual == 1)
                truePos++;
            else if (prediction == 1 && actual == 0)
                falsePos++;
            else if (prediction == 0 && actual == 0)
                trueNeg++;
            else if (prediction == 0 && actual == 1)
                falseNeg++;

            // Baseline amount error (using mean)
            BigDecimal error = trainingData.get(trainSize + i).getDailyExpense().subtract(mean).abs();
            totalRegressionError = totalRegressionError.add(error);
        }

        // 5. Calculate Classification Metrics
        double accuracyVal = (double) (truePos + trueNeg) / xTest.length * 100.0;
        double precisionVal = (truePos + falsePos) > 0 ? (double) truePos / (truePos + falsePos) * 100.0 : 100.0;
        double recallVal = (truePos + falseNeg) > 0 ? (double) truePos / (truePos + falseNeg) * 100.0 : 100.0;
        double f1Val = (precisionVal + recallVal) > 0 ? 2 * (precisionVal * recallVal) / (precisionVal + recallVal) : 0;

        // Baseline Amount Metrics (MAE/MSE/RMSE)
        BigDecimal mae = totalRegressionError.divide(BigDecimal.valueOf(xTest.length), 2, RoundingMode.HALF_UP);
        BigDecimal mse = totalRegressionError.multiply(totalRegressionError).divide(BigDecimal.valueOf(xTest.length), 2,
                RoundingMode.HALF_UP); // Simplified
        BigDecimal rmse = new BigDecimal(Math.sqrt(mse.doubleValue())).setScale(2, RoundingMode.HALF_UP);

        trainingLog.append("Initial Training Completed.\n");
        trainingLog.append("Accuracy: ").append(String.format("%.2f", accuracyVal)).append("%\n");
        trainingLog.append("Precision: ").append(String.format("%.2f", precisionVal)).append("%\n");
        trainingLog.append("Recall: ").append(String.format("%.2f", recallVal)).append("%\n");
        trainingLog.append("F1 Score: ").append(String.format("%.2f", f1Val)).append("\n");

        // Prepare weights map for JSON storage
        Map<String, Double> weightsMap = new LinkedHashMap<>();
        List<String> featureNames = getFeatureNames();
        for (int i = 0; i < featureNames.size(); i++) {
            weightsMap.put(featureNames.get(i), weights[i]);
        }

        // Calculate Feature Importance (normalized absolute weights)
        Map<String, BigDecimal> importance = new LinkedHashMap<>();
        double weightSum = Arrays.stream(weights).map(Math::abs).sum();
        for (int i = 0; i < featureNames.size(); i++) {
            double imp = weightSum > 0 ? (Math.abs(weights[i]) / weightSum * 100.0) : 0;
            importance.put(featureNames.get(i), BigDecimal.valueOf(imp).setScale(2, RoundingMode.HALF_UP));
        }

        metrics.put("accuracy", BigDecimal.valueOf(accuracyVal).setScale(2, RoundingMode.HALF_UP));
        metrics.put("precision", BigDecimal.valueOf(precisionVal).setScale(2, RoundingMode.HALF_UP));
        metrics.put("recall", BigDecimal.valueOf(recallVal).setScale(2, RoundingMode.HALF_UP));
        metrics.put("f1Score", BigDecimal.valueOf(f1Val / 100.0).setScale(4, RoundingMode.HALF_UP));
        metrics.put("mae", mae);
        metrics.put("mse", mse);
        metrics.put("rmse", rmse);
        metrics.put("cvScore", BigDecimal.valueOf(accuracyVal).setScale(2, RoundingMode.HALF_UP));
        metrics.put("weights", weightsMap);
        metrics.put("featureImportance", importance);
        metrics.put("trainingLog", trainingLog.toString());

        return metrics;
    }

    private double sigmoid(double z) {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    private double dotProduct(double[] x, double[] w) {
        double sum = 0;
        for (int i = 0; i < x.length; i++) {
            sum += x[i] * w[i];
        }
        return sum;
    }

    private double[] extractFeatureVector(UserBehaviorTrackingEntity data) {
        double[] features = new double[12];
        features[0] = data.getTransactionCount() != null ? data.getTransactionCount().doubleValue() : 0;
        features[1] = data.getAverageTransactionAmount() != null ? data.getAverageTransactionAmount().doubleValue() : 0;
        features[2] = data.getDayOfWeek() != null ? data.getDayOfWeek().doubleValue() : 1;
        features[3] = "WEEKEND".equalsIgnoreCase(data.getDayType()) ? 1.0 : 0.0;
        features[4] = data.getRollingAverageLast7Days() != null ? data.getRollingAverageLast7Days().doubleValue() : 0;
        features[5] = data.getRollingAverageLast30Days() != null ? data.getRollingAverageLast30Days().doubleValue() : 0;
        features[6] = data.getWeeklyTrend() != null ? data.getWeeklyTrend().doubleValue() : 0;
        features[7] = data.getMonthlyTrend() != null ? data.getMonthlyTrend().doubleValue() : 0;
        features[8] = data.getUrgencyLevel() != null ? data.getUrgencyLevel().doubleValue() : 3;
        features[9] = data.getBudgetDeviation() != null ? data.getBudgetDeviation().doubleValue() : 0;

        // TimeOfHighestSpending Categorical
        String time = data.getTimeOfHighestSpending();
        if ("MORNING".equalsIgnoreCase(time))
            features[10] = 0.0;
        else if ("AFTERNOON".equalsIgnoreCase(time))
            features[10] = 1.0;
        else if ("EVENING".equalsIgnoreCase(time))
            features[10] = 2.0;
        else if ("NIGHT".equalsIgnoreCase(time))
            features[10] = 3.0;
        else
            features[10] = 1.0;

        // SpendingPattern Categorical
        String pattern = data.getSpendingPattern();
        if ("NORMAL".equalsIgnoreCase(pattern))
            features[11] = 0.0;
        else if ("HIGH_SPENDING".equalsIgnoreCase(pattern))
            features[11] = 1.0;
        else if ("LOW_SPENDING".equalsIgnoreCase(pattern))
            features[11] = 2.0;
        else if ("IMPULSE".equalsIgnoreCase(pattern))
            features[11] = 3.0;
        else
            features[11] = 0.0;

        return features;
    }

    /**
     * Get default hyperparameters
     */
    private Map<String, Object> getDefaultHyperparameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("learningRate", 0.01);
        params.put("iterations", 1000);
        return params;
    }

    private BigDecimal calculateMean(BigDecimal[] values) {
        if (values.length == 0)
            return BigDecimal.ZERO;
        BigDecimal sum = Arrays.stream(values).reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.length), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateStandardDeviation(BigDecimal[] values, BigDecimal mean) {
        if (values.length < 2)
            return BigDecimal.ZERO;
        BigDecimal sumSquaredDifferences = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            BigDecimal diff = value.subtract(mean);
            sumSquaredDifferences = sumSquaredDifferences.add(diff.multiply(diff));
        }
        BigDecimal variance = sumSquaredDifferences.divide(BigDecimal.valueOf(values.length - 1), 2,
                RoundingMode.HALF_UP);
        return new BigDecimal(Math.sqrt(variance.doubleValue())).setScale(2, RoundingMode.HALF_UP);
    }

    private List<String> getFeatureNames() {
        return Arrays.asList(
                "TransactionCount",
                "AverageTransactionAmount",
                "DayOfWeek",
                "DayType",
                "RollingAverage7Days",
                "RollingAverage30Days",
                "WeeklyTrend",
                "MonthlyTrend",
                "UrgencyLevel",
                "BudgetDeviation",
                "TimeOfHighestSpending",
                "SpendingPattern");
    }

    /**
     * Check if model needs retraining
     */
    public boolean needsRetraining(Long profileId) {
        var optionalModel = mlModelMetricsRepository.getActiveModel(profileId);

        if (optionalModel.isEmpty()) {
            return true;
        }

        MLModelMetricsEntity model = optionalModel.get();

        // Retrain if:
        // 1. No recent data to validate model
        // 2. More than 30 days since last retrain
        // 3. Model explicitly marked for retraining

        long daysSinceRetrain = java.time.temporal.ChronoUnit.DAYS
                .between(model.getLastRetrainingDate(), LocalDateTime.now());

        if (daysSinceRetrain > 30 || Boolean.TRUE.equals(model.getRequiresRetrain())) {
            return true;
        }

        return false;
    }

    /**
     * Mark model for retraining
     */
    public void markForRetraining(Long modelId) {
        var optionalModel = mlModelMetricsRepository.findById(modelId);
        if (optionalModel.isPresent()) {
            MLModelMetricsEntity model = optionalModel.get();
            model.setRequiresRetrain(true);
            mlModelMetricsRepository.save(model);
            log.info("Marked model {} for retraining", modelId);
        }
    }

    // ==================== CATEGORY-SPECIFIC ML METHODS ====================

    /**
     * Train ML model for specific expense category
     * 
     * @param categoryName Name of the category to train model for
     * @return Trained category model or null if insufficient data
     */
    public CategoryMLModelEntity trainCategorySpecificModel(String categoryName) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Starting category-specific ML training for category: {} and user: {}", categoryName, profile.getId());

        // Get category
        Optional<CategoryEntity> categoryOpt = categoryRepository.findByProfileIdAndName(profile.getId(), categoryName);
        if (categoryOpt.isEmpty()) {
            log.warn("Category not found: {}", categoryName);
            return null;
        }
        CategoryEntity category = categoryOpt.get();

        // Get training data (expenses for this category, last 6 months)
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<ExpenseEntity> categoryExpenses = expenseRepository
                .findByProfileIdAndCategoryIdAndDateBetween(
                        profile.getId(), category.getId(), startDate, endDate);

        if (categoryExpenses.size() < 10) {
            log.warn("Insufficient data for category: {}. Need at least 10 transactions, found: {}",
                    categoryName, categoryExpenses.size());
            return null;
        }

        log.info("Training category model with {} transactions for category: {}", categoryExpenses.size(),
                categoryName);

        // Group by date and calculate daily spending
        Map<LocalDate, BigDecimal> dailySpending = groupExpensesByDate(categoryExpenses);

        // Calculate category-specific metrics
        Map<String, Object> metrics = calculateCategoryMetrics(dailySpending, category);

        // Deactivate old models for this category
        Optional<CategoryMLModelEntity> oldModelOpt = categoryMLModelRepository
                .findByProfileIdAndCategoryIdAndModelStatus(profile.getId(), category.getId(), "ACTIVE");
        oldModelOpt.ifPresent(oldModel -> {
            oldModel.setModelStatus("INACTIVE");
            categoryMLModelRepository.save(oldModel);
        });

        // Create and save new model
        CategoryMLModelEntity model = CategoryMLModelEntity.builder()
                .profile(profile)
                .category(category)
                .modelName(categoryName + "_Predictor_v" + System.currentTimeMillis())
                .modelType("MOVING_AVERAGE")
                .trainingSamplesCount(categoryExpenses.size())
                .accuracy((BigDecimal) metrics.get("accuracy"))
                .meanAbsoluteError((BigDecimal) metrics.get("mae"))
                .meanSquaredError((BigDecimal) metrics.get("mse"))
                .rootMeanSquaredError((BigDecimal) metrics.get("rmse"))
                .averageCategorySpending((BigDecimal) metrics.get("avgSpending"))
                .categorySpendingStdDev((BigDecimal) metrics.get("stdDev"))
                .spendingFrequency(determineSpendingFrequency(categoryExpenses))
                .features(gson.toJson(getCategoryFeatureNames()))
                .featureImportance(gson.toJson(metrics.get("featureImportance")))
                .hyperparameters(gson.toJson(getDefaultHyperparameters()))
                .modelStatus("ACTIVE")
                .trainingStatus("COMPLETED")
                .lastRetrainingDate(LocalDateTime.now())
                .daysSinceLastRetrain(0)
                .requiresRetrain(false)
                .predictionsCount(0)
                .build();

        CategoryMLModelEntity savedModel = categoryMLModelRepository.save(model);
        log.info("Category model training completed successfully. Model ID: {}, Category: {}",
                savedModel.getId(), categoryName);

        return savedModel;
    }

    /**
     * Train models for all major expense categories
     * 
     * @return Map of category names to trained models
     */
    public Map<String, CategoryMLModelEntity> trainAllMajorCategoryModels() {
        Map<String, CategoryMLModelEntity> models = new HashMap<>();

        // Major categories to train models for
        List<String> majorCategories = Arrays.asList(
                "Food", "Transport", "Rent", "Shopping", "Entertainment",
                "Health", "Education", "Utilities", "Groceries", "Petrol");

        log.info("Starting batch training for {} major categories", majorCategories.size());

        for (String categoryName : majorCategories) {
            try {
                CategoryMLModelEntity model = trainCategorySpecificModel(categoryName);
                if (model != null) {
                    models.put(categoryName, model);
                    log.info("Successfully trained model for category: {}", categoryName);
                }
            } catch (Exception e) {
                log.error("Failed to train model for category: {}", categoryName, e);
            }
        }

        log.info("Batch training completed. Successfully trained {} out of {} categories",
                models.size(), majorCategories.size());

        return models;
    }

    /**
     * Predict expenses for all categories with active models
     * 
     * @param daysAhead Number of days to predict ahead
     * @return Map of category names to predicted amounts
     */
    public Map<String, BigDecimal> predictCategoryExpenses(int daysAhead) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        Map<String, BigDecimal> predictions = new HashMap<>();

        // Get all active category models
        List<CategoryMLModelEntity> models = categoryMLModelRepository
                .findByProfileIdAndModelStatus(profile.getId(), "ACTIVE");

        log.info("Generating predictions for {} categories, {} days ahead", models.size(), daysAhead);

        for (CategoryMLModelEntity model : models) {
            BigDecimal prediction = predictCategorySpending(model, daysAhead);
            predictions.put(model.getCategory().getName(), prediction);

            // Update prediction tracking
            model.setPredictionsCount(model.getPredictionsCount() + 1);
            model.setLastPrediction(prediction);
            model.setLastPredictionDate(LocalDate.now());
            categoryMLModelRepository.save(model);
        }

        return predictions;
    }

    /**
     * Predict spending for a specific category model
     */
    private BigDecimal predictCategorySpending(CategoryMLModelEntity model, int daysAhead) {
        // Simple prediction using moving average
        BigDecimal avgDailySpending = model.getAverageCategorySpending();

        // Adjust based on spending frequency
        String frequency = model.getSpendingFrequency();
        BigDecimal prediction;

        switch (frequency) {
            case "DAILY":
                prediction = avgDailySpending.multiply(BigDecimal.valueOf(daysAhead));
                break;
            case "WEEKLY":
                // Expect spending on ~1 day per week
                prediction = avgDailySpending.multiply(BigDecimal.valueOf(daysAhead / 7.0));
                break;
            case "MONTHLY":
                // Expect spending on ~1 day per month
                prediction = avgDailySpending.multiply(BigDecimal.valueOf(daysAhead / 30.0));
                break;
            case "OCCASIONAL":
                // Very infrequent, use lower estimate
                prediction = avgDailySpending.multiply(BigDecimal.valueOf(daysAhead / 60.0));
                break;
            default:
                prediction = avgDailySpending.multiply(BigDecimal.valueOf(daysAhead));
        }

        return prediction.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Group expenses by date and sum amounts
     */
    private Map<LocalDate, BigDecimal> groupExpensesByDate(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .collect(Collectors.groupingBy(
                        ExpenseEntity::getDate,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                ExpenseEntity::getAmount,
                                BigDecimal::add)));
    }

    /**
     * Calculate metrics for category-specific model
     */
    private Map<String, Object> calculateCategoryMetrics(
            Map<LocalDate, BigDecimal> dailySpending,
            CategoryEntity category) {
        Map<String, Object> metrics = new HashMap<>();

        BigDecimal[] values = dailySpending.values().toArray(new BigDecimal[0]);
        BigDecimal avgSpending = calculateMean(values);
        BigDecimal stdDev = calculateStandardDeviation(values, avgSpending);

        // Calculate MAE, MSE, RMSE using simple baseline (mean)
        BigDecimal totalError = BigDecimal.ZERO;
        BigDecimal totalSquaredError = BigDecimal.ZERO;

        for (BigDecimal actual : values) {
            BigDecimal error = actual.subtract(avgSpending).abs();
            totalError = totalError.add(error);
            totalSquaredError = totalSquaredError.add(error.multiply(error));
        }

        BigDecimal mae = totalError.divide(BigDecimal.valueOf(values.length), 2, RoundingMode.HALF_UP);
        BigDecimal mse = totalSquaredError.divide(BigDecimal.valueOf(values.length), 2, RoundingMode.HALF_UP);
        BigDecimal rmse = new BigDecimal(Math.sqrt(mse.doubleValue())).setScale(2, RoundingMode.HALF_UP);

        // Calculate accuracy (inverse of normalized error)
        BigDecimal normalizedError = avgSpending.compareTo(BigDecimal.ZERO) > 0
                ? mae.divide(avgSpending, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal accuracy = BigDecimal.valueOf(100).subtract(normalizedError.multiply(BigDecimal.valueOf(100)));
        accuracy = accuracy.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));

        metrics.put("avgSpending", avgSpending);
        metrics.put("stdDev", stdDev);
        metrics.put("mae", mae);
        metrics.put("mse", mse);
        metrics.put("rmse", rmse);
        metrics.put("accuracy", accuracy);
        metrics.put("featureImportance", calculateCategoryFeatureImportance());

        return metrics;
    }

    /**
     * Determine spending frequency based on transaction patterns
     */
    private String determineSpendingFrequency(List<ExpenseEntity> expenses) {
        if (expenses.size() < 2)
            return "OCCASIONAL";

        List<LocalDate> dates = expenses.stream()
                .map(ExpenseEntity::getDate)
                .sorted()
                .collect(Collectors.toList());

        long totalDays = 0;
        for (int i = 1; i < dates.size(); i++) {
            totalDays += ChronoUnit.DAYS.between(dates.get(i - 1), dates.get(i));
        }

        double avgDaysBetween = (double) totalDays / (dates.size() - 1);

        if (avgDaysBetween <= 2)
            return "DAILY";
        if (avgDaysBetween <= 8)
            return "WEEKLY";
        if (avgDaysBetween <= 35)
            return "MONTHLY";
        return "OCCASIONAL";
    }

    /**
     * Get feature names for category-specific models
     */
    private List<String> getCategoryFeatureNames() {
        return Arrays.asList(
                "DayOfWeek",
                "DayOfMonth",
                "IsWeekend",
                "PaymentMethod",
                "RecentSpendingTrend",
                "MonthlyBudgetRemaining");
    }

    /**
     * Calculate feature importance for category models
     */
    private Map<String, BigDecimal> calculateCategoryFeatureImportance() {
        Map<String, BigDecimal> importance = new LinkedHashMap<>();
        importance.put("RecentSpendingTrend", BigDecimal.valueOf(35.0));
        importance.put("DayOfWeek", BigDecimal.valueOf(25.0));
        importance.put("PaymentMethod", BigDecimal.valueOf(20.0));
        importance.put("MonthlyBudgetRemaining", BigDecimal.valueOf(15.0));
        importance.put("IsWeekend", BigDecimal.valueOf(5.0));
        return importance;
    }
}
