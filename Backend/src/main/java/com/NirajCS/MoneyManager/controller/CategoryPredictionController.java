package com.NirajCS.MoneyManager.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.CategoryPredictionDTO;
import com.NirajCS.MoneyManager.dto.MultiCategoryPredictionDTO;
import com.NirajCS.MoneyManager.entity.CategoryMLModelEntity;
import com.NirajCS.MoneyManager.services.MLModelTrainingService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for category-specific ML predictions
 */
@RestController
@RequestMapping("/api/ml/categories")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class CategoryPredictionController {

    private final MLModelTrainingService mlModelTrainingService;

    /**
     * Train ML model for a specific category
     * POST /api/ml/categories/train/{categoryName}
     */
    @PostMapping("/train/{categoryName}")
    public ResponseEntity<?> trainCategoryModel(@PathVariable String categoryName) {
        try {
            log.info("Received request to train model for category: {}", categoryName);
            CategoryMLModelEntity model = mlModelTrainingService.trainCategorySpecificModel(categoryName);

            if (model == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "Insufficient data to train model for category: " + categoryName
                                        + ". Need at least 10 transactions."));
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Model trained successfully for category: " + categoryName,
                    "model", model));
        } catch (Exception e) {
            log.error("Error training model for category: {}", categoryName, e);
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "success", false,
                            "message", "Error training model: " + e.getMessage()));
        }
    }

    /**
     * Train models for all major categories
     * POST /api/ml/categories/train/all
     */
    @PostMapping("/train/all")
    public ResponseEntity<?> trainAllModels() {
        try {
            log.info("Received request to train all major category models");
            Map<String, CategoryMLModelEntity> models = mlModelTrainingService.trainAllMajorCategoryModels();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Trained " + models.size() + " category models successfully",
                    "trainedCategories", models.keySet(),
                    "models", models));
        } catch (Exception e) {
            log.error("Error training all category models", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "success", false,
                            "message", "Error training models: " + e.getMessage()));
        }
    }

    /**
     * Get predictions for all categories
     * GET /api/ml/categories/predictions?daysAhead=7
     */
    @GetMapping("/predictions")
    public ResponseEntity<?> getPredictions(
            @RequestParam(defaultValue = "7") int daysAhead) {
        try {
            log.info("Received request for category predictions, daysAhead: {}", daysAhead);

            if (daysAhead < 1 || daysAhead > 90) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "daysAhead must be between 1 and 90"));
            }

            Map<String, BigDecimal> predictions = mlModelTrainingService.predictCategoryExpenses(daysAhead);

            if (predictions.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message",
                        "No trained models found. Please train models first using /api/ml/categories/train/all"));
            }

            // Build response DTO
            MultiCategoryPredictionDTO response = buildPredictionResponse(predictions, daysAhead);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "predictions", response));
        } catch (Exception e) {
            log.error("Error generating predictions", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "success", false,
                            "message", "Error generating predictions: " + e.getMessage()));
        }
    }

    /**
     * Get prediction for a specific category
     * GET /api/ml/categories/predictions/{categoryName}?daysAhead=7
     */
    @GetMapping("/predictions/{categoryName}")
    public ResponseEntity<?> getCategoryPrediction(
            @PathVariable String categoryName,
            @RequestParam(defaultValue = "7") int daysAhead) {
        try {
            log.info("Received request for prediction for category: {}, daysAhead: {}", categoryName, daysAhead);

            if (daysAhead < 1 || daysAhead > 90) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "daysAhead must be between 1 and 90"));
            }

            Map<String, BigDecimal> predictions = mlModelTrainingService.predictCategoryExpenses(daysAhead);

            if (!predictions.containsKey(categoryName)) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message",
                        "No trained model found for category: " + categoryName + ". Please train the model first."));
            }

            BigDecimal prediction = predictions.get(categoryName);

            CategoryPredictionDTO response = CategoryPredictionDTO.builder()
                    .categoryName(categoryName)
                    .predictedAmount(prediction)
                    .daysAhead(daysAhead)
                    .predictionDate(LocalDate.now())
                    .build();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "prediction", response));
        } catch (Exception e) {
            log.error("Error generating prediction for category: {}", categoryName, e);
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "success", false,
                            "message", "Error generating prediction: " + e.getMessage()));
        }
    }

    /**
     * Build multi-category prediction response
     */
    private MultiCategoryPredictionDTO buildPredictionResponse(
            Map<String, BigDecimal> predictions, int daysAhead) {

        List<CategoryPredictionDTO> categoryPredictions = new ArrayList<>();
        BigDecimal totalPredicted = BigDecimal.ZERO;

        for (Map.Entry<String, BigDecimal> entry : predictions.entrySet()) {
            CategoryPredictionDTO categoryPrediction = CategoryPredictionDTO.builder()
                    .categoryName(entry.getKey())
                    .predictedAmount(entry.getValue())
                    .daysAhead(daysAhead)
                    .predictionDate(LocalDate.now())
                    .build();

            categoryPredictions.add(categoryPrediction);
            totalPredicted = totalPredicted.add(entry.getValue());
        }

        return MultiCategoryPredictionDTO.builder()
                .daysAhead(daysAhead)
                .totalPredictedExpense(totalPredicted.setScale(2, RoundingMode.HALF_UP))
                .categoryPredictions(categoryPredictions)
                .predictionDate(LocalDate.now())
                .totalCategoriesAnalyzed(predictions.size())
                .overallTrend("STABLE")
                .build();
    }
}
