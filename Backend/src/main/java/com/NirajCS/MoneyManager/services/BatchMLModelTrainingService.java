package com.NirajCS.MoneyManager.services;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.entity.MLModelMetricsEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.MLModelMetricsRepository;
import com.NirajCS.MoneyManager.repository.ProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Batch ML Model Training Service for All Users
 * 
 * Automatically trains linear regression models for all users in the system
 * Runs on a scheduled basis (every day at 2 AM) and can be manually triggered
 * 
 * @author Your Name
 * @version 1.0
 * @since 2024
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BatchMLModelTrainingService {

    private final MLModelTrainingService mlModelTrainingService;
    private final ProfileRepository profileRepository;
    private final MLModelMetricsRepository mlModelMetricsRepository;
    private final ProfileServices profileServices;

    private static final int BATCH_SIZE = 10;
    private static final int THREAD_POOL_SIZE = 4;
    private static final long TIMEOUT_MINUTES = 30;

    /**
     * Scheduled task to retrain all user models daily at 2 AM
     * 
     * Cron expression: 0 0 2 * * ?
     * - Runs every day
     * - At 2:00 AM
     * - Timezone: Server default
     * 
     * Override in application.properties: ml.training.schedule.cron
     */
    @Scheduled(cron = "${ml.training.schedule.cron:0 0 2 * * ?}")
    public void retrainAllUserModelsScheduled() {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("Starting SCHEDULED batch ML model retraining for all users");
        log.info("Timestamp: {}", LocalDateTime.now());
        log.info("═══════════════════════════════════════════════════════════");

        retrainAllUserModels();

        log.info("═══════════════════════════════════════════════════════════");
        log.info("Scheduled batch training completed at {}", LocalDateTime.now());
        log.info("═══════════════════════════════════════════════════════════");
    }

    /**
     * Retrain models for all users
     * Can be called manually via admin endpoint or auto-scheduled
     */
    public synchronized Map<String, Object> retrainAllUserModels() {
        long startTime = System.currentTimeMillis();

        Map<String, Object> results = new HashMap<>();
        List<ProfileEntity> allProfiles = profileRepository.findAll();
        log.info("Found {} users to process", allProfiles.size());

        List<Map<String, Object>> successfulTrainings = Collections.synchronizedList(new ArrayList<>());
        List<Map<String, Object>> failedTrainings = Collections.synchronizedList(new ArrayList<>());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        List<Future<?>> futures = new ArrayList<>();

        try {
            // Split users into batches
            List<List<ProfileEntity>> batches = partitionList(allProfiles, BATCH_SIZE);
            log.info("Processing {} users in {} batches", allProfiles.size(), batches.size());

            for (List<ProfileEntity> batch : batches) {
                Future<?> future = executor.submit(() -> processBatch(batch, successfulTrainings, failedTrainings));
                futures.add(future);
            }

            // Wait for all futures to complete
            for (Future<?> future : futures) {
                try {
                    future.get(TIMEOUT_MINUTES, TimeUnit.MINUTES);
                } catch (TimeoutException e) {
                    log.error("Batch processing timed out after {} minutes", TIMEOUT_MINUTES);
                    future.cancel(true);
                } catch (Exception e) {
                    log.error("Error waiting for batch to complete", e);
                }
            }
        } finally {
            executor.shutdown();
        }

        long elapsedTime = System.currentTimeMillis() - startTime;

        // Compile results
        results.put("success", true);
        results.put("timestamp", LocalDateTime.now());
        results.put("totalUsers", allProfiles.size());
        results.put("successfulTrainings", successfulTrainings.size());
        results.put("failedTrainings", failedTrainings.size());
        results.put("successRate", 
            allProfiles.size() > 0 ? (successfulTrainings.size() * 100.0 / allProfiles.size()) : 0);
        results.put("elapsedTimeSeconds", elapsedTime / 1000.0);
        results.put("successfulModels", successfulTrainings);
        results.put("failedUsers", failedTrainings);

        logResults(results);

        return results;
    }

    /**
     * Process a batch of users for model training
     */
    private void processBatch(List<ProfileEntity> batch, 
                            List<Map<String, Object>> successList,
                            List<Map<String, Object>> failureList) {
        log.info("Processing batch of {} users", batch.size());

        for (ProfileEntity profile : batch) {
            try {
                // Check if retraining is needed
                if (!mlModelTrainingService.needsRetraining(profile.getId())) {
                    log.debug("User {} model doesn't need retraining yet", profile.getId());
                    continue;
                }

                log.info("Retraining model for user: {}", profile.getId());

                // Train model
                MLModelMetricsEntity model = mlModelTrainingService.trainDailyExpensePredictorModel();

                if (model != null) {
                    Map<String, Object> successEntry = new HashMap<>();
                    successEntry.put("userId", profile.getId());
                    successEntry.put("email", profile.getEmail());
                    successEntry.put("modelId", model.getId());
                    successEntry.put("accuracy", model.getAccuracy());
                    successEntry.put("mae", model.getMeanAbsoluteError());
                    successEntry.put("trainingSamples", model.getTrainingSamplesCount());
                    successEntry.put("trainingTimestamp", model.getLastRetrainingDate());

                    successList.add(successEntry);
                    log.info("✓ Successfully trained model for user: {} (Accuracy: {}%)", 
                        profile.getId(), model.getAccuracy());
                } else {
                    Map<String, Object> failureEntry = new HashMap<>();
                    failureEntry.put("userId", profile.getId());
                    failureEntry.put("email", profile.getEmail());
                    failureEntry.put("reason", "Insufficient training data (< 30 days)");
                    failureEntry.put("timestamp", LocalDateTime.now());

                    failureList.add(failureEntry);
                    log.warn("✗ Insufficient data for user: {}", profile.getId());
                }
            } catch (Exception e) {
                Map<String, Object> failureEntry = new HashMap<>();
                failureEntry.put("userId", profile.getId());
                failureEntry.put("email", profile.getEmail());
                failureEntry.put("reason", e.getMessage());
                failureEntry.put("timestamp", LocalDateTime.now());

                failureList.add(failureEntry);
                log.error("✗ Failed to train model for user: {}", profile.getId(), e);
            }
        }
    }

    /**
     * Retrain only models that need retraining
     * Used to optimize performance by skipping users whose models are still valid
     */
    public Map<String, Object> retrainModelsNeedingRetrain() {
        log.info("Starting selective retraining (only models needing retrain)");

        List<ProfileEntity> usersNeedingRetrain = profileRepository.findAll().stream()
            .filter(profile -> mlModelTrainingService.needsRetraining(profile.getId()))
            .collect(Collectors.toList());

        log.info("Found {} users needing model retraining out of {} total users",
            usersNeedingRetrain.size(), profileRepository.count());

        if (usersNeedingRetrain.isEmpty()) {
            return Map.of(
                "success", true,
                "message", "No models need retraining at this time",
                "timestamp", LocalDateTime.now()
            );
        }

        // Retrain only these users
        Map<String, Object> results = new HashMap<>();
        List<Map<String, Object>> successfulTrainings = Collections.synchronizedList(new ArrayList<>());
        List<Map<String, Object>> failedTrainings = Collections.synchronizedList(new ArrayList<>());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        try {
            List<List<ProfileEntity>> batches = partitionList(usersNeedingRetrain, BATCH_SIZE);

            List<Future<?>> futures = batches.stream()
                .map(batch -> executor.submit(() -> processBatch(batch, successfulTrainings, failedTrainings)))
                .collect(Collectors.toList());

            for (Future<?> future : futures) {
                future.get(TIMEOUT_MINUTES, TimeUnit.MINUTES);
            }
        } catch (Exception e) {
            log.error("Error during selective retraining", e);
        } finally {
            executor.shutdown();
        }

        results.put("success", true);
        results.put("timestamp", LocalDateTime.now());
        results.put("usersProcessed", usersNeedingRetrain.size());
        results.put("successfulTrainings", successfulTrainings.size());
        results.put("failedTrainings", failedTrainings.size());
        results.put("details", successfulTrainings);

        return results;
    }

    /**
     * Get statistics about ML model training across all users
     */
    public Map<String, Object> getTrainingStatistics() {
        long totalModels = mlModelMetricsRepository.count();
        
        // Get all models and calculate statistics
        List<MLModelMetricsEntity> allModels = mlModelMetricsRepository.findAll();
        
        long activeModels = 0;
        long inactiveModels = 0;
        long modelsNeedingRetrain = 0;

        for (MLModelMetricsEntity model : allModels) {
            if (model.getModelStatus() != null && model.getModelStatus().equals("ACTIVE")) {
                activeModels++;
            } else {
                inactiveModels++;
            }
            if (Boolean.TRUE.equals(model.getRequiresRetrain())) {
                modelsNeedingRetrain++;
            }
        }

        // Calculate average metrics
        java.math.BigDecimal avgAccuracy = allModels.isEmpty() ? 
            java.math.BigDecimal.ZERO :
            allModels.stream()
                .map(MLModelMetricsEntity::getAccuracy)
                .filter(acc -> acc != null)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add)
                .divide(java.math.BigDecimal.valueOf(Math.max(1, allModels.size())), 2, RoundingMode.HALF_UP);

        java.math.BigDecimal avgMAE = allModels.isEmpty() ? 
            java.math.BigDecimal.ZERO :
            allModels.stream()
                .map(MLModelMetricsEntity::getMeanAbsoluteError)
                .filter(mae -> mae != null)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add)
                .divide(java.math.BigDecimal.valueOf(Math.max(1, allModels.size())), 2, RoundingMode.HALF_UP);

        // Accuracy distribution
        Map<String, Long> accuracyDistribution = allModels.stream()
            .collect(Collectors.groupingBy(m -> {
                java.math.BigDecimal acc = m.getAccuracy();
                if (acc == null) return "UNKNOWN";
                if (acc.compareTo(java.math.BigDecimal.valueOf(90)) >= 0) return "EXCELLENT (90+%)";
                if (acc.compareTo(java.math.BigDecimal.valueOf(80)) >= 0) return "GOOD (80-90%)";
                if (acc.compareTo(java.math.BigDecimal.valueOf(70)) >= 0) return "FAIR (70-80%)";
                return "POOR (<70%)";
            }, Collectors.counting()));

        Map<String, Object> stats = new HashMap<>();
        stats.put("timestamp", LocalDateTime.now());
        stats.put("totalModels", totalModels);
        stats.put("activeModels", activeModels);
        stats.put("inactiveModels", inactiveModels);
        stats.put("modelsNeedingRetrain", modelsNeedingRetrain);
        stats.put("retrainingRequired", (modelsNeedingRetrain * 100.0) / Math.max(totalModels, 1));
        stats.put("averageAccuracy", avgAccuracy);
        stats.put("averageMAE", avgMAE);
        stats.put("accuracyDistribution", accuracyDistribution);
        stats.put("totalUsers", profileRepository.count());

        return stats;
    }

    /**
     * Get detailed report on model health
     */
    public Map<String, Object> getModelHealthReport() {
        List<MLModelMetricsEntity> allModels = mlModelMetricsRepository.findAll();

        List<Map<String, Object>> modelsWithHealth = allModels.stream()
            .map(this::assessModelHealth)
            .collect(Collectors.toList());

        // Sort by health score
        modelsWithHealth.sort((m1, m2) -> 
            Double.compare((Double) m2.get("healthScore"), (Double) m1.get("healthScore"))
        );

        Map<String, Object> report = new HashMap<>();
        report.put("timestamp", LocalDateTime.now());
        report.put("totalModels", allModels.size());
        report.put("healthyModels", modelsWithHealth.stream()
            .filter(m -> (Double) m.get("healthScore") >= 80)
            .count());
        report.put("modelsNeedingAttention", modelsWithHealth.stream()
            .filter(m -> (Double) m.get("healthScore") < 80)
            .count());
        report.put("detailedReport", modelsWithHealth);

        return report;
    }

    /**
     * Assess health of individual model
     */
    private Map<String, Object> assessModelHealth(MLModelMetricsEntity model) {
        Map<String, Object> health = new HashMap<>();
        health.put("modelId", model.getId());
        health.put("userId", model.getProfile().getId());
        health.put("modelName", model.getModelName());
        health.put("modelStatus", model.getModelStatus());
        health.put("accuracy", model.getAccuracy());
        health.put("mae", model.getMeanAbsoluteError());
        health.put("trainingSamples", model.getTrainingSamplesCount());
        health.put("daysSinceRetrain", model.getDaysSinceLastRetrain());
        health.put("needsRetrain", model.getRequiresRetrain());
        health.put("lastRetrainingDate", model.getLastRetrainingDate());

        // Calculate health score (0-100)
        double healthScore = 0;
        
        // 40% from accuracy
        double accuracyScore = model.getAccuracy().doubleValue() * 0.4;
        health.put("accuracy_score", accuracyScore);
        healthScore += accuracyScore;

        // 30% from recent data (max 30 days)
        int daysOld = model.getDaysSinceLastRetrain() != null ? model.getDaysSinceLastRetrain() : 0;
        double recencyScore = Math.max(0, (30 - daysOld) / 30.0 * 100 * 0.3);
        health.put("recency_score", recencyScore);
        healthScore += recencyScore;

        // 30% from model status
        double statusScore = model.getRequiresRetrain() ? 0 : 30;
        health.put("status_score", statusScore);
        healthScore += statusScore;

        health.put("healthScore", healthScore);
        health.put("status", healthScore >= 80 ? "HEALTHY" : healthScore >= 60 ? "FAIR" : "NEEDS_ATTENTION");

        return health;
    }

    /**
     * Partition list into smaller batches
     */
    private <T> List<List<T>> partitionList(List<T> list, int partitionSize) {
        List<List<T>> partitions = new ArrayList<>();
        for (int i = 0; i < list.size(); i += partitionSize) {
            partitions.add(new ArrayList<>(list.subList(i, Math.min(i + partitionSize, list.size()))));
        }
        return partitions;
    }

    /**
     * Log training results summary
     */
    private void logResults(Map<String, Object> results) {
        log.info("");
        log.info("╔════════════════════════════════════════════════════════════╗");
        log.info("║         ML MODEL BATCH TRAINING RESULTS SUMMARY            ║");
        log.info("╠════════════════════════════════════════════════════════════╣");
        log.info("║ Total Users Processed:    {}", String.format("%-34s║", results.get("totalUsers")));
        log.info("║ Successful Trainings:     {}", String.format("%-34s║", results.get("successfulTrainings")));
        log.info("║ Failed Trainings:         {}", String.format("%-34s║", results.get("failedTrainings")));
        log.info("║ Success Rate:             {}", String.format("%-34s║", 
            String.format("%.2f%%", (Double) results.get("successRate"))));
        log.info("║ Total Time Elapsed:       {}", String.format("%-34s║", 
            String.format("%.2f seconds", (Double) results.get("elapsedTimeSeconds"))));
        log.info("║ Timestamp:                {}", String.format("%-34s║", results.get("timestamp")));
        log.info("╚════════════════════════════════════════════════════════════╝");
        log.info("");
    }
}
