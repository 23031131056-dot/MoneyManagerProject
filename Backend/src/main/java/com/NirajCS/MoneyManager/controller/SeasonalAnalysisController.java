package com.NirajCS.MoneyManager.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.FestivalBudgetDTO;
import com.NirajCS.MoneyManager.dto.SeasonalPatternDTO;
import com.NirajCS.MoneyManager.services.SeasonalAnalysisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for seasonal analysis and festival spending patterns
 */
@RestController
@RequestMapping("/api/analytics/seasonal")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:5173")
public class SeasonalAnalysisController {

    private final SeasonalAnalysisService seasonalAnalysisService;

    /**
     * Get all seasonal patterns
     */
    @GetMapping("/patterns")
    public ResponseEntity<List<SeasonalPatternDTO>> getSeasonalPatterns() {
        log.info("GET /api/analytics/seasonal/patterns");
        List<SeasonalPatternDTO> patterns = seasonalAnalysisService.detectSeasonalPatterns();
        return ResponseEntity.ok(patterns);
    }

    /**
     * Get upcoming festivals with budget recommendations
     */
    @GetMapping("/festivals/upcoming")
    public ResponseEntity<List<FestivalBudgetDTO>> getUpcomingFestivals() {
        log.info("GET /api/analytics/seasonal/festivals/upcoming");
        List<FestivalBudgetDTO> festivals = seasonalAnalysisService.getUpcomingFestivalBudgets();
        return ResponseEntity.ok(festivals);
    }

    /**
     * Analyze specific festival spending
     */
    @GetMapping("/festivals/{festivalName}")
    public ResponseEntity<Map<String, Object>> analyzeFestival(@PathVariable String festivalName) {
        log.info("GET /api/analytics/seasonal/festivals/{}", festivalName);
        Map<String, Object> analysis = seasonalAnalysisService.analyzeFestivalSpending(festivalName);
        return ResponseEntity.ok(analysis);
    }

    /**
     * Predict festival expenses
     */
    @GetMapping("/festivals/{festivalName}/predict")
    public ResponseEntity<Map<String, Object>> predictFestivalExpenses(@PathVariable String festivalName) {
        log.info("GET /api/analytics/seasonal/festivals/{}/predict", festivalName);

        BigDecimal prediction = seasonalAnalysisService.predictFestivalExpenses(festivalName);

        Map<String, Object> response = Map.of(
                "festivalName", festivalName,
                "predictedExpense", prediction,
                "currency", "INR");

        return ResponseEntity.ok(response);
    }

    /**
     * Analyze month-end spending patterns
     */
    @GetMapping("/month-end")
    public ResponseEntity<Map<String, Object>> analyzeMonthEndPatterns() {
        log.info("GET /api/analytics/seasonal/month-end");
        Map<String, Object> analysis = seasonalAnalysisService.analyzeMonthEndPatterns();
        return ResponseEntity.ok(analysis);
    }

    /**
     * Get seasonal predictions for upcoming festivals
     */
    @GetMapping("/predictions")
    public ResponseEntity<List<Map<String, Object>>> getSeasonalPredictions() {
        log.info("GET /api/analytics/seasonal/predictions");
        List<Map<String, Object>> predictions = seasonalAnalysisService.getSeasonalPredictions();
        return ResponseEntity.ok(predictions);
    }

    /**
     * Get AI insights for seasonal spending
     */
    @GetMapping("/insights")
    public ResponseEntity<List<String>> getSeasonalInsights() {
        log.info("GET /api/analytics/seasonal/insights");
        List<String> insights = seasonalAnalysisService.getSeasonalInsights();
        return ResponseEntity.ok(insights);
    }

    /**
     * Trigger seasonal pattern analysis
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, String>> triggerAnalysis() {
        log.info("POST /api/analytics/seasonal/analyze");

        seasonalAnalysisService.analyzeAndUpdatePatterns();

        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Seasonal pattern analysis completed"));
    }
}
