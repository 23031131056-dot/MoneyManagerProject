package com.NirajCS.MoneyManager.services;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.google.gson.Gson;

public class MLModelTrainingServiceTest {

    private MLModelTrainingService mlModelTrainingService;
    private Gson gson = new Gson();

    @BeforeEach
    public void setUp() {
        // Instantiate with null repositories as they are not used in the math logic
        mlModelTrainingService = new MLModelTrainingService(null, null, null, null, null, null, gson);
    }

    @Test
    public void testLogisticRegressionTrainingLogic() throws Exception {
        // Create dummy training data
        List<UserBehaviorTrackingEntity> trainingData = new ArrayList<>();

        // Populate with synthetic data: half normal, half anomalies
        for (int i = 0; i < 40; i++) {
            UserBehaviorTrackingEntity data = new UserBehaviorTrackingEntity();
            data.setTrackingDate(LocalDate.now().minusDays(i));
            data.setTransactionCount(5);
            data.setAverageTransactionAmount(BigDecimal.valueOf(100));
            data.setDayOfWeek(1);
            data.setDayType("WEEKDAY");
            data.setRollingAverageLast7Days(BigDecimal.valueOf(500));
            data.setRollingAverageLast30Days(BigDecimal.valueOf(500));
            data.setWeeklyTrend(BigDecimal.ONE);
            data.setMonthlyTrend(BigDecimal.ONE);
            data.setUrgencyLevel(3);
            data.setBudgetDeviation(BigDecimal.ZERO);
            data.setTimeOfHighestSpending("AFTERNOON");
            data.setSpendingPattern("NORMAL");

            if (i < 10) {
                // Anomaly (Class 1)
                data.setDailyExpense(BigDecimal.valueOf(2000));
            } else {
                // Normal (Class 0)
                data.setDailyExpense(BigDecimal.valueOf(500));
            }
            trainingData.add(data);
        }

        ProfileEntity profile = new ProfileEntity();
        profile.setId(1L);

        // Access private method for testing
        java.lang.reflect.Method method = MLModelTrainingService.class
                .getDeclaredMethod("calculateLogisticRegressionMetrics", List.class, ProfileEntity.class);
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Map<String, Object> metrics = (Map<String, Object>) method.invoke(mlModelTrainingService, trainingData,
                profile);

        // Verify metrics
        assertNotNull(metrics);
        assertTrue(metrics.containsKey("accuracy"));
        assertTrue(metrics.containsKey("weights"));
        assertTrue(metrics.containsKey("precision"));
        assertTrue(metrics.containsKey("recall"));
        assertTrue(metrics.containsKey("f1Score"));

        BigDecimal accuracy = (BigDecimal) metrics.get("accuracy");
        assertTrue(accuracy.compareTo(BigDecimal.valueOf(50)) > 0,
                "Accuracy should be reasonably high for synthetic separable data");

        @SuppressWarnings("unchecked")
        Map<String, Double> weights = (Map<String, Double>) metrics.get("weights");
        assertNotNull(weights);
        assertFalse(weights.isEmpty());

        System.out.println("Trained Weights: " + weights);
        System.out.println("Accuracy: " + accuracy + "%");
    }
}
