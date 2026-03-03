package com.NirajCS.MoneyManager.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.NirajCS.MoneyManager.dto.AnomalyDetectionDTO;
import com.NirajCS.MoneyManager.services.AlertService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller for anomaly detection and alerts
 */
@RestController
@RequestMapping("/api/anomalies")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:5173")
public class AnomalyDetectionController {

    private final AlertService alertService;

    /**
     * Detect all category anomalies
     */
    @GetMapping
    public ResponseEntity<List<AnomalyDetectionDTO>> detectAnomalies() {
        log.info("GET /api/anomalies");
        List<AnomalyDetectionDTO> anomalies = alertService.detectCategoryAnomalies();
        return ResponseEntity.ok(anomalies);
    }

    /**
     * Get recent anomalies
     */
    @GetMapping("/recent")
    public ResponseEntity<List<AnomalyDetectionDTO>> getRecentAnomalies(
            @RequestParam(defaultValue = "7") int days) {
        log.info("GET /api/anomalies/recent?days={}", days);
        List<AnomalyDetectionDTO> anomalies = alertService.getRecentAnomalies(days);
        return ResponseEntity.ok(anomalies);
    }

    /**
     * Trigger anomaly detection
     */
    @PostMapping("/detect")
    public ResponseEntity<Map<String, Object>> triggerAnomalyDetection() {
        log.info("POST /api/anomalies/detect");

        List<AnomalyDetectionDTO> anomalies = alertService.detectCategoryAnomalies();

        Map<String, Object> response = Map.of(
                "status", "success",
                "anomaliesDetected", anomalies.size(),
                "anomalies", anomalies);

        return ResponseEntity.ok(response);
    }
}
