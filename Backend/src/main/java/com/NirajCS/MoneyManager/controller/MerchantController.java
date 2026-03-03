package com.NirajCS.MoneyManager.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.MerchantDTO;
import com.NirajCS.MoneyManager.services.MerchantIntelligenceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for merchant intelligence features
 */
@RestController
@RequestMapping("/api/merchants")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:5173")
public class MerchantController {

    private final MerchantIntelligenceService merchantIntelligenceService;

    /**
     * Get all merchants
     */
    @GetMapping
    public ResponseEntity<List<MerchantDTO>> getAllMerchants() {
        log.info("GET /api/merchants");
        List<MerchantDTO> merchants = merchantIntelligenceService.getAllMerchants();
        return ResponseEntity.ok(merchants);
    }

    /**
     * Get top merchants by spending
     */
    @GetMapping("/top")
    public ResponseEntity<List<MerchantDTO>> getTopMerchants(
            @RequestParam(defaultValue = "10") int limit) {
        log.info("GET /api/merchants/top?limit={}", limit);
        List<MerchantDTO> merchants = merchantIntelligenceService.getTopMerchants(limit);
        return ResponseEntity.ok(merchants);
    }

    /**
     * Get recent merchants (last 30 days)
     */
    @GetMapping("/recent")
    public ResponseEntity<List<MerchantDTO>> getRecentMerchants() {
        log.info("GET /api/merchants/recent");
        List<MerchantDTO> merchants = merchantIntelligenceService.getRecentMerchants();
        return ResponseEntity.ok(merchants);
    }

    /**
     * Get merchant spending breakdown by category
     */
    @GetMapping("/breakdown")
    public ResponseEntity<Map<String, BigDecimal>> getSpendingBreakdown() {
        log.info("GET /api/merchants/breakdown");
        Map<String, BigDecimal> breakdown = merchantIntelligenceService.getMerchantSpendingBreakdown();
        return ResponseEntity.ok(breakdown);
    }
}
