package com.NirajCS.MoneyManager.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.CategorySuggestionDTO;
import com.NirajCS.MoneyManager.services.AutoCategorizationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for auto-categorization features
 */
@RestController
@RequestMapping("/api/categorization")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:5173")
public class AutoCategorizationController {

    private final AutoCategorizationService autoCategorizationService;

    /**
     * Get category suggestions for a description and merchant
     */
    @PostMapping("/suggest")
    public ResponseEntity<List<CategorySuggestionDTO>> getSuggestions(
            @RequestBody Map<String, String> request) {
        log.info("POST /api/categorization/suggest");

        String description = request.get("description");
        String merchant = request.get("merchant");

        List<CategorySuggestionDTO> suggestions = autoCategorizationService.getSuggestedCategories(description,
                merchant);

        return ResponseEntity.ok(suggestions);
    }

    /**
     * Learn from user category correction
     */
    @PostMapping("/learn")
    public ResponseEntity<Map<String, String>> learnFromCorrection(
            @RequestBody Map<String, Long> request) {
        log.info("POST /api/categorization/learn");

        Long expenseId = request.get("expenseId");
        Long oldCategoryId = request.get("oldCategoryId");
        Long newCategoryId = request.get("newCategoryId");

        autoCategorizationService.learnFromUserCorrection(expenseId, oldCategoryId, newCategoryId);

        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Learning from your correction"));
    }

    /**
     * Get categorization accuracy metrics
     */
    @GetMapping("/accuracy")
    public ResponseEntity<Map<String, Integer>> getAccuracy() {
        log.info("GET /api/categorization/accuracy");

        Map<String, Integer> metrics = autoCategorizationService.getCategorizationAccuracy();

        return ResponseEntity.ok(metrics);
    }

    /**
     * Get supported categories
     */
    @GetMapping("/supported-categories")
    public ResponseEntity<List<String>> getSupportedCategories() {
        log.info("GET /api/categorization/supported-categories");

        List<String> categories = autoCategorizationService.getSupportedCategories();

        return ResponseEntity.ok(categories);
    }
}
