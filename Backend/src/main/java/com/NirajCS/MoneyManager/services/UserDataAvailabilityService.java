package com.NirajCS.MoneyManager.services;

import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.NirajCS.MoneyManager.repository.UserBehaviorTrackingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service to assess user data availability and determine recommendation level
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserDataAvailabilityService {

    private final UserBehaviorTrackingRepository behaviorRepository;
    private final ProfileServices profileServices;

    /**
     * Data availability levels
     */
    public enum DataLevel {
        NO_DATA(0, "No data collected"),
        INITIAL(1, "0-7 days"),
        EMERGING(2, "8-14 days"),
        DEVELOPMENT(3, "15-29 days"),
        ADEQUATE(4, "30-89 days"),
        OPTIMAL(5, "90+ days");

        private final int level;
        private final String description;

        DataLevel(int level, String description) {
            this.level = level;
            this.description = description;
        }

        public int getLevel() {
            return level;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * Assess user's data availability level
     */
    public DataAssessment assessDataAvailability(Long profileId) {
        log.info("Assessing data availability for profile: {}", profileId);

        LocalDate today = LocalDate.now();
        List<UserBehaviorTrackingEntity> trackingData = behaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, today.minusDays(120), today);

        if (trackingData.isEmpty()) {
            log.debug("No behavior tracking data found for profile: {}", profileId);
            return DataAssessment.builder()
                    .dataLevel(DataLevel.NO_DATA)
                    .daysOfData(0)
                    .confidence(0)
                    .hasAboutThirtyDays(false)
                    .hasSixMonths(false)
                    .daysUntilNextLevel(7)
                    .message("Start tracking your expenses to get personalized recommendations")
                    .build();
        }

        // Calculate days of data
        int daysOfData = trackingData.size();
        LocalDate oldestDate = trackingData.get(trackingData.size() - 1).getTrackingDate();
        int actualDaysDifference = (int) java.time.temporal.ChronoUnit.DAYS.between(oldestDate, today);

        DataLevel level = determineDataLevel(daysOfData);
        int confidence = calculateConfidence(level);
        long daysUntilNextLevel = calculateDaysUntilNextLevel(level, daysOfData);

        log.info("Data assessment - Days: {}, Level: {}, Confidence: {}%", daysOfData, level, confidence);

        return DataAssessment.builder()
                .dataLevel(level)
                .daysOfData(daysOfData)
                .confidence(confidence)
                .hasAboutThirtyDays(daysOfData >= 28)
                .hasSixMonths(daysOfData >= 180)
                .daysUntilNextLevel(daysUntilNextLevel)
                .message(getDataLevelMessage(level))
                .build();
    }

    /**
     * Get current profile's data assessment
     */
    public DataAssessment getCurrentUserDataAssessment() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        return assessDataAvailability(profile.getId());
    }

    /**
     * Determine data level based on days of data
     */
    private DataLevel determineDataLevel(int daysOfData) {
        if (daysOfData == 0) {
            return DataLevel.NO_DATA;
        } else if (daysOfData <= 7) {
            return DataLevel.INITIAL;
        } else if (daysOfData <= 14) {
            return DataLevel.EMERGING;
        } else if (daysOfData <= 29) {
            return DataLevel.DEVELOPMENT;
        } else if (daysOfData <= 89) {
            return DataLevel.ADEQUATE;
        } else {
            return DataLevel.OPTIMAL;
        }
    }

    /**
     * Calculate confidence level based on data availability
     */
    private int calculateConfidence(DataLevel level) {
        return switch (level) {
            case NO_DATA -> 0;
            case INITIAL -> 25;
            case EMERGING -> 45;
            case DEVELOPMENT -> 65;
            case ADEQUATE -> 80;
            case OPTIMAL -> 92;
        };
    }

    /**
     * Calculate days until next data level
     */
    private long calculateDaysUntilNextLevel(DataLevel currentLevel, int daysOfData) {
        return switch (currentLevel) {
            case NO_DATA -> 7L - daysOfData;
            case INITIAL -> 15L - daysOfData;
            case EMERGING -> 30L - daysOfData;
            case DEVELOPMENT -> 90L - daysOfData;
            case ADEQUATE -> 180L - daysOfData;
            case OPTIMAL -> 0L;
        };
    }

    /**
     * Get descriptive message for data level
     */
    private String getDataLevelMessage(DataLevel level) {
        return switch (level) {
            case NO_DATA -> "Welcome! Start tracking your expenses to get personalized recommendations.";
            case INITIAL -> "Great start! You're collecting your first week of data. Keep adding your expenses.";
            case EMERGING -> "Good progress! You're building a pattern. Continue for more accurate predictions.";
            case DEVELOPMENT -> "Excellent! Your spending patterns are becoming clear. You're almost to advanced insights.";
            case ADEQUATE -> "Strong data foundation! ML models are now providing predictions with 80% confidence.";
            case OPTIMAL -> "Outstanding! You have 6+ months of data. Maximum insights and accuracy available.";
        };
    }

    /**
     * Data Assessment DTO
     */
    public static class DataAssessment {
        private DataLevel dataLevel;
        private int daysOfData;
        private int confidence;
        private boolean hasAboutThirtyDays;
        private boolean hasSixMonths;
        private long daysUntilNextLevel;
        private String message;

        // Lombok-like builder
        public static DataAssessmentBuilder builder() {
            return new DataAssessmentBuilder();
        }

        public static class DataAssessmentBuilder {
            private DataLevel dataLevel;
            private int daysOfData;
            private int confidence;
            private boolean hasAboutThirtyDays;
            private boolean hasSixMonths;
            private long daysUntilNextLevel;
            private String message;

            public DataAssessmentBuilder dataLevel(DataLevel dataLevel) {
                this.dataLevel = dataLevel;
                return this;
            }

            public DataAssessmentBuilder daysOfData(int daysOfData) {
                this.daysOfData = daysOfData;
                return this;
            }

            public DataAssessmentBuilder confidence(int confidence) {
                this.confidence = confidence;
                return this;
            }

            public DataAssessmentBuilder hasAboutThirtyDays(boolean hasAboutThirtyDays) {
                this.hasAboutThirtyDays = hasAboutThirtyDays;
                return this;
            }

            public DataAssessmentBuilder hasSixMonths(boolean hasSixMonths) {
                this.hasSixMonths = hasSixMonths;
                return this;
            }

            public DataAssessmentBuilder daysUntilNextLevel(long daysUntilNextLevel) {
                this.daysUntilNextLevel = daysUntilNextLevel;
                return this;
            }

            public DataAssessmentBuilder message(String message) {
                this.message = message;
                return this;
            }

            public DataAssessment build() {
                DataAssessment assessment = new DataAssessment();
                assessment.dataLevel = this.dataLevel;
                assessment.daysOfData = this.daysOfData;
                assessment.confidence = this.confidence;
                assessment.hasAboutThirtyDays = this.hasAboutThirtyDays;
                assessment.hasSixMonths = this.hasSixMonths;
                assessment.daysUntilNextLevel = this.daysUntilNextLevel;
                assessment.message = this.message;
                return assessment;
            }
        }

        public DataLevel getDataLevel() {
            return dataLevel;
        }

        public int getDaysOfData() {
            return daysOfData;
        }

        public int getConfidence() {
            return confidence;
        }

        public boolean isHasAboutThirtyDays() {
            return hasAboutThirtyDays;
        }

        public boolean isHasSixMonths() {
            return hasSixMonths;
        }

        public long getDaysUntilNextLevel() {
            return daysUntilNextLevel;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return "DataAssessment{" +
                    "dataLevel=" + dataLevel +
                    ", daysOfData=" + daysOfData +
                    ", confidence=" + confidence +
                    ", hasAboutThirtyDays=" + hasAboutThirtyDays +
                    ", hasSixMonths=" + hasSixMonths +
                    ", daysUntilNextLevel=" + daysUntilNextLevel +
                    ", message='" + message + '\'' +
                    '}';
        }
    }
}
