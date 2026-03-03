package com.NirajCS.MoneyManager.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.BudgetAdjustmentDTO;
import com.NirajCS.MoneyManager.dto.BudgetInsightDTO;
import com.NirajCS.MoneyManager.services.BudgetRecommendationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for budget recommendations and insights
 */
@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:5173")
public class BudgetRecommendationController {

    private final BudgetRecommendationService budgetRecommendationService;

    /**
     * Get category-wise budget suggestions
     */
    @GetMapping("/suggestions")
    public ResponseEntity<Map<String, BigDecimal>> getCategoryBudgets() {
        log.info("GET /api/budget/suggestions");
        Map<String, BigDecimal> budgets = budgetRecommendationService.suggestCategoryBudgets();
        return ResponseEntity.ok(budgets);
    }

    /**
     * Get budget insights
     */
    @GetMapping("/insights")
    public ResponseEntity<List<BudgetInsightDTO>> getBudgetInsights() {
        log.info("GET /api/budget/insights");
        List<BudgetInsightDTO> insights = budgetRecommendationService.generateBudgetInsights();
        return ResponseEntity.ok(insights);
    }

    /**
     * Get budget adjustment recommendations
     */
    @GetMapping("/adjustments")
    public ResponseEntity<List<BudgetAdjustmentDTO>> getBudgetAdjustments() {
        log.info("GET /api/budget/adjustments");
        List<BudgetAdjustmentDTO> adjustments = budgetRecommendationService.recommendAdjustments();
        return ResponseEntity.ok(adjustments);
    }

    /**
     * Calculate optimal savings
     */
    @GetMapping("/optimal-savings")
    public ResponseEntity<Map<String, Object>> getOptimalSavings() {
        log.info("GET /api/budget/optimal-savings");

        BigDecimal optimalSavings = budgetRecommendationService.calculateOptimalSavings();

        Map<String, Object> response = Map.of(
                "optimalSavings", optimalSavings,
                "percentage", 20,
                "rule", "50-30-20",
                "currency", "INR");

        return ResponseEntity.ok(response);
    }

    /**
     * Get 50-30-20 rule allocation
     */
    @GetMapping("/50-30-20")
    public ResponseEntity<Map<String, BigDecimal>> get50_30_20Allocation() {
        log.info("GET /api/budget/50-30-20");

        // This would need income parameter or get from service
        BigDecimal monthlyIncome = BigDecimal.valueOf(50000); // Placeholder
        Map<String, BigDecimal> allocation = budgetRecommendationService.apply50_30_20Rule(monthlyIncome);

        return ResponseEntity.ok(allocation);
    }

    /**
     * Get category allocation percentages
     */
    @GetMapping("/allocations")
    public ResponseEntity<Map<String, Double>> getCategoryAllocations() {
        log.info("GET /api/budget/allocations");
        Map<String, Double> allocations = budgetRecommendationService.calculateCategoryAllocations();
        return ResponseEntity.ok(allocations);
    }

    /**
     * Get overspending categories
     */
    @GetMapping("/overspending")
    public ResponseEntity<Map<String, Object>> getOverspendingCategories() {
        log.info("GET /api/budget/overspending");

        List<String> categories = budgetRecommendationService.detectOverspendingCategories();

        Map<String, Object> response = Map.of(
                "overspendingCategories", categories,
                "count", categories.size());

        return ResponseEntity.ok(response);
    }
}
