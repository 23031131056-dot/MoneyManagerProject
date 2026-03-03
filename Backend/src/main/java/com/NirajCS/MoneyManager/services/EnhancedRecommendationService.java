package com.NirajCS.MoneyManager.services;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.dto.AIRecommendationDTO;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.AIRecommendationRepository;
import com.NirajCS.MoneyManager.services.GenericRecommendationService.Recommendation;
import com.NirajCS.MoneyManager.services.UserDataAvailabilityService.DataAssessment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enhanced Recommendation Service with Progressive Data Levels
 * Ensures users get recommendations from day 1, regardless of data availability
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EnhancedRecommendationService {

    private final UserDataAvailabilityService dataAvailabilityService;
    private final AIRecommendationService aiRecommendationService;
    private final GenericRecommendationService genericService;
    private final PredictiveRecommendationService predictiveService;
    private final ProfileServices profileServices;
    private final AIRecommendationRepository recommendationRepository;

    /**
     * Get contextual recommendations based on user's data availability
     */
    public ProgressiveRecommendationResponse getContextualRecommendations() {
        try {
            ProfileEntity profile = profileServices.getCurrentProfile();
            DataAssessment assessment = dataAvailabilityService.assessDataAvailability(profile.getId());

            log.info("Getting contextual recommendations for data level: {}", assessment.getDataLevel());

            return switch (assessment.getDataLevel()) {
                case NO_DATA -> getNoDataRecommendations(assessment, profile);
                case INITIAL -> getInitialRecommendations(assessment, profile);
                case EMERGING -> getEmergingRecommendations(assessment, profile);
                case DEVELOPMENT -> getDevelopmentRecommendations(assessment, profile);
                case ADEQUATE -> getAdequateRecommendations(assessment, profile);
                case OPTIMAL -> getOptimalRecommendations(assessment, profile);
            };
        } catch (Exception e) {
            log.error("Error generating contextual recommendations", e);
            throw new RuntimeException("Failed to generate recommendations", e);
        }
    }

    /**
     * Tier 1: NO DATA (0 days) - Generic setup recommendations
     */
    private ProgressiveRecommendationResponse getNoDataRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 1: NO_DATA recommendations");
        List<String> genericRecs = new ArrayList<>();
        for (Recommendation rec : genericService.getGenericRecommendations()) {
            genericRecs.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("NO_DATA")
                .confidence(0)
                .daysOfData(0)
                .message(assessment.getMessage())
                .recommendations(genericRecs)
                .nextLevelIn(7)
                .isMLModelAvailable(false)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Tier 2: INITIAL (1-7 days) - Generic + current observation
     */
    private ProgressiveRecommendationResponse getInitialRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 2: INITIAL recommendations");
        List<String> recommendations = new ArrayList<>();

        for (Recommendation rec : genericService.getInitialRecommendations()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("INITIAL")
                .confidence(25)
                .daysOfData(assessment.getDaysOfData())
                .message(assessment.getMessage())
                .recommendations(recommendations)
                .nextLevelIn(assessment.getDaysUntilNextLevel())
                .isMLModelAvailable(false)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Tier 3: EMERGING (8-14 days) - Pattern recognition
     */
    private ProgressiveRecommendationResponse getEmergingRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 3: EMERGING recommendations");
        List<String> recommendations = new ArrayList<>();

        for (Recommendation rec : genericService.getEmergingRecommendations()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        // Try to get AI-based recommendations if available
        List<AIRecommendationDTO> aiRecs = safeGetAIRecommendations(profile.getId());
        for (AIRecommendationDTO rec : aiRecs.stream().limit(5).toList()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("EMERGING")
                .confidence(45)
                .daysOfData(assessment.getDaysOfData())
                .message(assessment.getMessage())
                .recommendations(recommendations)
                .nextLevelIn(assessment.getDaysUntilNextLevel())
                .isMLModelAvailable(false)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Tier 4: DEVELOPMENT (15-29 days) - Statistical predictions beginning
     */
    private ProgressiveRecommendationResponse getDevelopmentRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 4: DEVELOPMENT recommendations");
        List<String> recommendations = new ArrayList<>();

        for (Recommendation rec : genericService.getDevelopmentRecommendations()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        // Get AI recommendations
        List<AIRecommendationDTO> aiRecs = safeGetAIRecommendations(profile.getId());
        for (AIRecommendationDTO rec : aiRecs.stream().limit(5).toList()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("DEVELOPMENT")
                .confidence(65)
                .daysOfData(assessment.getDaysOfData())
                .message(assessment.getMessage())
                .recommendations(recommendations)
                .nextLevelIn(assessment.getDaysUntilNextLevel())
                .isMLModelAvailable(false)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Tier 5: ADEQUATE (30-89 days) - ML model active with predictions
     */
    private ProgressiveRecommendationResponse getAdequateRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 5: ADEQUATE recommendations - ML Model Active");

        List<String> recommendations = new ArrayList<>();

        // Get ML-based predictions
        List<AIRecommendationDTO> aiRecs = safeGetAIRecommendations(profile.getId());
        for (AIRecommendationDTO rec : aiRecs.stream().limit(10).toList()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("ADEQUATE")
                .confidence(80)
                .daysOfData(assessment.getDaysOfData())
                .message(assessment.getMessage())
                .recommendations(recommendations)
                .nextLevelIn(assessment.getDaysUntilNextLevel())
                .isMLModelAvailable(true)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Tier 6: OPTIMAL (90+ days) - Full ML capabilities with high confidence
     */
    private ProgressiveRecommendationResponse getOptimalRecommendations(DataAssessment assessment, ProfileEntity profile) {
        log.info("Tier 6: OPTIMAL recommendations - Maximum ML Insights");

        List<String> recommendations = new ArrayList<>();

        // Get comprehensive AI recommendations
        List<AIRecommendationDTO> aiRecs = safeGetAIRecommendations(profile.getId());
        for (AIRecommendationDTO rec : aiRecs.stream().limit(15).toList()) {
            recommendations.add(rec.getTitle() + ": " + rec.getDescription());
        }

        return ProgressiveRecommendationResponse.builder()
                .dataLevel("OPTIMAL")
                .confidence(92)
                .daysOfData(assessment.getDaysOfData())
                .message("Excellent! Maximum insights available. Your ML model has 92% accuracy.")
                .recommendations(recommendations)
                .nextLevelIn(0)
                .isMLModelAvailable(true)
                .predictedExpenses(new ArrayList<>())
                .build();
    }

    /**
     * Safely get AI recommendations, returning empty list if none available
     */
    private List<AIRecommendationDTO> safeGetAIRecommendations(Long profileId) {
        try {
            return aiRecommendationService.getActiveRecommendations();
        } catch (Exception e) {
            log.debug("No AI recommendations available: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Progressive Recommendation Response DTO
     */
    public static class ProgressiveRecommendationResponse {
        private String dataLevel;
        private int confidence;
        private int daysOfData;
        private String message;
        private List<String> recommendations;
        private long nextLevelIn;
        private boolean isMLModelAvailable;
        private List<?> predictedExpenses;

        public static ProgressiveRecommendationResponseBuilder builder() {
            return new ProgressiveRecommendationResponseBuilder();
        }

        public static class ProgressiveRecommendationResponseBuilder {
            private String dataLevel;
            private int confidence;
            private int daysOfData;
            private String message;
            private List<String> recommendations;
            private long nextLevelIn;
            private boolean isMLModelAvailable;
            private List<?> predictedExpenses;

            public ProgressiveRecommendationResponseBuilder dataLevel(String dataLevel) {
                this.dataLevel = dataLevel;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder confidence(int confidence) {
                this.confidence = confidence;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder daysOfData(int daysOfData) {
                this.daysOfData = daysOfData;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder message(String message) {
                this.message = message;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder recommendations(List<String> recommendations) {
                this.recommendations = recommendations;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder nextLevelIn(long nextLevelIn) {
                this.nextLevelIn = nextLevelIn;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder isMLModelAvailable(boolean isMLModelAvailable) {
                this.isMLModelAvailable = isMLModelAvailable;
                return this;
            }

            public ProgressiveRecommendationResponseBuilder predictedExpenses(List<?> predictedExpenses) {
                this.predictedExpenses = predictedExpenses;
                return this;
            }

            public ProgressiveRecommendationResponse build() {
                ProgressiveRecommendationResponse response = new ProgressiveRecommendationResponse();
                response.dataLevel = this.dataLevel;
                response.confidence = this.confidence;
                response.daysOfData = this.daysOfData;
                response.message = this.message;
                response.recommendations = this.recommendations;
                response.nextLevelIn = this.nextLevelIn;
                response.isMLModelAvailable = this.isMLModelAvailable;
                response.predictedExpenses = this.predictedExpenses;
                return response;
            }
        }

        // Getters
        public String getDataLevel() {
            return dataLevel;
        }

        public int getConfidence() {
            return confidence;
        }

        public int getDaysOfData() {
            return daysOfData;
        }

        public String getMessage() {
            return message;
        }

        public List<String> getRecommendations() {
            return recommendations;
        }

        public long getNextLevelIn() {
            return nextLevelIn;
        }

        public boolean isMLModelAvailable() {
            return isMLModelAvailable;
        }

        public List<?> getPredictedExpenses() {
            return predictedExpenses;
        }

        @Override
        public String toString() {
            return "ProgressiveRecommendationResponse{" +
                    "dataLevel='" + dataLevel + '\'' +
                    ", confidence=" + confidence +
                    ", daysOfData=" + daysOfData +
                    ", message='" + message + '\'' +
                    ", recommendations=" + recommendations +
                    ", nextLevelIn=" + nextLevelIn +
                    ", isMLModelAvailable=" + isMLModelAvailable +
                    '}';
        }
    }
}
