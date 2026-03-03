package com.NirajCS.MoneyManager.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.NirajCS.MoneyManager.services.BatchMLModelTrainingService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Admin Controller for ML Model Management
 * 
 * Provides endpoints for administrators to:
 * - Trigger batch model training for all users
 * - Monitor training statistics
 * - Check model health across the system
 * 
 * All endpoints require ROLE_ADMIN authority
 * 
 * @author Your Name
 * @version 1.0
 */
@RestController
@RequestMapping("/api/admin/ml")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class MLAdminController {

    private final BatchMLModelTrainingService batchMLModelTrainingService;

    /**
     * GET /api/admin/ml/training-stats
     * Get statistics on ML model training across all users
     * 
     * @return Statistics including total models, active models, needs retrain count
     */
    @GetMapping("/training-stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getTrainingStats() {
        log.info("Admin requested ML training statistics");

        try {
            Map<String, Object> stats = batchMLModelTrainingService.getTrainingStatistics();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", stats,
                    "message", "ML training statistics retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving training statistics", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Error retrieving training statistics: " + e.getMessage()));
        }
    }

    /**
     * GET /api/admin/ml/model-health
     * Get health status and detailed report of all models
     * 
     * @return Detailed health report for all models
     */
    @GetMapping("/model-health")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getModelHealth() {
        log.info("Admin requested model health report");

        try {
            Map<String, Object> health = batchMLModelTrainingService.getModelHealthReport();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", health,
                    "message", "Model health report retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving model health", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Error retrieving model health: " + e.getMessage()));
        }
    }

    /**
     * POST /api/admin/ml/retrain-all
     * Manually trigger batch ML model retraining for ALL users
     * 
     * This endpoint:
     * - Trains/retrains models for all users in parallel
     * - Uses thread pool for efficient processing
     * - Returns detailed results including success/failure counts
     * - Can take 3-50 minutes depending on user count
     * 
     * @return Results of batch retraining operation
     */
    @PostMapping("/retrain-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> manualTriggerBatchRetrain() {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("ADMIN triggered manual batch ML model retraining for ALL users");
        log.info("═══════════════════════════════════════════════════════════");

        try {
            long startTime = System.currentTimeMillis();

            Map<String, Object> results = batchMLModelTrainingService.retrainAllUserModels();

            long elapsedTime = System.currentTimeMillis() - startTime;

            log.info("Batch retraining completed in {} seconds", (elapsedTime / 1000));

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Batch ML model retraining initiated and completed",
                    "results", results,
                    "totalExecutionTimeSeconds", (double) elapsedTime / 1000));
        } catch (Exception e) {
            log.error("Error during batch retraining", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Error during batch retraining: " + e.getMessage(),
                    "error", e.getClass().getSimpleName()));
        }
    }

    /**
     * POST /api/admin/ml/retrain-selective
     * Retrain only models that need retraining
     * 
     * This is more efficient than retrain-all as it skips users whose models
     * are still valid. Checks the "requiresRetrain" flag and age of models.
     * 
     * @return Results of selective retraining
     */
    @PostMapping("/retrain-selective")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> selectiveRetrain() {
        log.info("ADMIN triggered SELECTIVE model retraining (only models needing retrain)");

        try {
            long startTime = System.currentTimeMillis();

            Map<String, Object> results = batchMLModelTrainingService.retrainModelsNeedingRetrain();

            long elapsedTime = System.currentTimeMillis() - startTime;

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Selective model retraining completed",
                    "results", results,
                    "executionTimeSeconds", (double) elapsedTime / 1000));
        } catch (Exception e) {
            log.error("Error during selective retraining", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Error during selective retraining: " + e.getMessage()));
        }
    }

    /**
     * GET /api/admin/ml/training-info
     * Get general information about ML training system
     * 
     * @return System configuration and general information
     */
    @GetMapping("/training-info")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getTrainingInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("systemName", "Logistic Regression ML Model Training System");
        info.put("version", "1.0");
        info.put("modelType", "LOGISTIC_REGRESSION");
        info.put("description", "Trains expense prediction models for all users");

        Map<String, Object> configuration = new HashMap<>();
        configuration.put("trainTestSplit", "80-20");
        configuration.put("trainingDataWindow", "6 months");
        configuration.put("minimumDataRequired", "30 days");
        configuration.put("retrainingInterval", "30 days");
        configuration.put("validationStrategy", "K-Fold (5 folds)");
        configuration.put("featuresCount", 12);
        configuration.put("batchProcessingSize", 10);
        configuration.put("parallelThreads", 4);
        configuration.put("timeoutMinutes", 30);

        info.put("configuration", configuration);

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("getAllStats", "GET /api/admin/ml/training-stats");
        endpoints.put("getModelHealth", "GET /api/admin/ml/model-health");
        endpoints.put("trainAllModels", "POST /api/admin/ml/retrain-all");
        endpoints.put("trainSelectiveModels", "POST /api/admin/ml/retrain-selective");
        endpoints.put("systemInfo", "GET /api/admin/ml/training-info");

        info.put("availableEndpoints", endpoints);

        Map<String, String> metrics = new HashMap<>();
        metrics.put("MAE", "Mean Absolute Error");
        metrics.put("MSE", "Mean Squared Error");
        metrics.put("RMSE", "Root Mean Squared Error");
        metrics.put("Accuracy", "Model accuracy percentage");
        metrics.put("Precision", "Classification precision");
        metrics.put("Recall", "Classification recall");
        metrics.put("F1Score", "Harmonic mean of precision and recall");

        info.put("metricsCalculated", metrics);

        Map<String, String> features = new HashMap<>();
        features.put("1", "TransactionCount");
        features.put("2", "AverageTransactionAmount");
        features.put("3", "DayOfWeek");
        features.put("4", "DayType");
        features.put("5", "RollingAverage7Days");
        features.put("6", "RollingAverage30Days");
        features.put("7", "WeeklyTrend");
        features.put("8", "MonthlyTrend");
        features.put("9", "UrgencyLevel");
        features.put("10", "BudgetDeviation");
        features.put("11", "TimeOfHighestSpending");
        features.put("12", "SpendingPattern");

        info.put("modelFeatures", features);

        return ResponseEntity.ok(info);
    }

    /**
     * GET /api/admin/ml/system-health
     * Quick health check of the ML system
     * 
     * @return Health status of the ML system
     */
    @GetMapping("/system-health")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getSystemHealth() {
        try {
            Map<String, Object> health = new HashMap<>();
            health.put("status", "UP");
            health.put("timestamp", java.time.LocalDateTime.now());

            // Get statistics
            Map<String, Object> stats = batchMLModelTrainingService.getTrainingStatistics();
            health.put("totalModels", stats.get("totalModels"));
            health.put("activeModels", stats.get("activeModels"));
            health.put("modelsNeedingRetrain", stats.get("modelsNeedingRetrain"));
            health.put("averageAccuracy", stats.get("averageAccuracy"));

            // Determine overall system health status
            long totalModels = (long) stats.get("totalModels");
            long activeModels = (long) stats.get("activeModels");
            long needsRetrain = (long) stats.get("modelsNeedingRetrain");

            if (totalModels == 0) {
                health.put("systemStatus", "NO_DATA");
            } else if (activeModels == 0) {
                health.put("systemStatus", "WARNING - No active models");
            } else if (needsRetrain > (totalModels * 0.5)) {
                health.put("systemStatus", "WARNING - >50% models need retrain");
            } else {
                health.put("systemStatus", "HEALTHY");
            }

            return ResponseEntity.ok(health);
        } catch (Exception e) {
            log.error("Error checking system health", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "DOWN",
                    "error", e.getMessage()));
        }
    }
}
