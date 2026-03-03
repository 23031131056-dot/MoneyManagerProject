package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.entity.IncomeEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.IncomeRepository;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * Service for analyzing income patterns and stability
 * Provides ML-ready insights for income prediction and financial planning
 */
@Service
@AllArgsConstructor
public class IncomeAnalysisService {

    private final IncomeRepository incomeRepository;
    private final ProfileServices profileServices;

    /**
     * Comprehensive income pattern analysis
     */
    public IncomePatternAnalysis analyzeIncomePatterns(Long profileId) {
        ProfileEntity profile = profileServices.findById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(12); // Analyze last 12 months

        List<IncomeEntity> incomes = incomeRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        if (incomes.isEmpty()) {
            return IncomePatternAnalysis.builder()
                    .totalIncome(BigDecimal.ZERO)
                    .averageMonthlyIncome(BigDecimal.ZERO)
                    .stabilityScore(0.0)
                    .incomeSourceCount(0)
                    .hasRecurringIncome(false)
                    .build();
        }

        // Calculate metrics
        BigDecimal totalIncome = incomes.stream()
                .map(IncomeEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> sourceDistribution = calculateSourceDistribution(incomes);
        double stabilityScore = calculateStabilityScore(incomes);
        BigDecimal avgMonthlyIncome = calculateAverageMonthlyIncome(incomes);
        boolean hasRecurring = incomes.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsRecurring()));

        return IncomePatternAnalysis.builder()
                .totalIncome(totalIncome)
                .averageMonthlyIncome(avgMonthlyIncome)
                .stabilityScore(stabilityScore)
                .incomeSourceCount(sourceDistribution.size())
                .sourceDistribution(sourceDistribution)
                .hasRecurringIncome(hasRecurring)
                .primaryIncomeSource(findPrimarySource(incomes))
                .monthlyTrend(calculateMonthlyTrend(incomes))
                .build();
    }

    /**
     * Calculate income stability score (0-100)
     * Higher score = more stable income
     */
    public Double calculateIncomeStability(Long profileId) {
        ProfileEntity profile = profileServices.findById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<IncomeEntity> incomes = incomeRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        return calculateStabilityScore(incomes);
    }

    /**
     * Predict next month's income based on historical patterns
     */
    public BigDecimal predictMonthlyIncome(Long profileId) {
        ProfileEntity profile = profileServices.findById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<IncomeEntity> incomes = incomeRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        if (incomes.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // Calculate weighted average (recent months weighted higher)
        Map<YearMonth, BigDecimal> monthlyIncomes = groupByMonth(incomes);

        BigDecimal prediction = BigDecimal.ZERO;
        double totalWeight = 0.0;
        int monthIndex = 0;

        for (Map.Entry<YearMonth, BigDecimal> entry : monthlyIncomes.entrySet()) {
            double weight = 1.0 + (monthIndex * 0.2); // More recent = higher weight
            prediction = prediction.add(entry.getValue().multiply(new BigDecimal(weight)));
            totalWeight += weight;
            monthIndex++;
        }

        return totalWeight > 0 ? prediction.divide(new BigDecimal(totalWeight), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }

    /**
     * Get income source distribution
     */
    public Map<String, BigDecimal> getIncomeSourceDistribution(Long profileId) {
        ProfileEntity profile = profileServices.findById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<IncomeEntity> incomes = incomeRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        return calculateSourceDistribution(incomes);
    }

    /**
     * Detect income anomalies (unusual income patterns)
     */
    public List<IncomeAnomaly> detectIncomeAnomalies(Long profileId) {
        ProfileEntity profile = profileServices.findById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<IncomeEntity> incomes = incomeRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        if (incomes.size() < 3) {
            return new ArrayList<>();
        }

        // Calculate average and standard deviation
        BigDecimal avgAmount = incomes.stream()
                .map(IncomeEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(incomes.size()), 2, RoundingMode.HALF_UP);

        double stdDev = calculateStandardDeviation(incomes, avgAmount);
        BigDecimal threshold = avgAmount.add(new BigDecimal(stdDev * 2)); // 2 standard deviations

        List<IncomeAnomaly> anomalies = new ArrayList<>();

        for (IncomeEntity income : incomes) {
            if (income.getAmount().compareTo(threshold) > 0) {
                anomalies.add(IncomeAnomaly.builder()
                        .incomeId(income.getId())
                        .amount(income.getAmount())
                        .date(income.getDate())
                        .source(income.getSource())
                        .expectedAmount(avgAmount)
                        .deviationPercentage(calculateDeviation(income.getAmount(), avgAmount))
                        .anomalyType("UNUSUALLY_HIGH")
                        .build());
            }
        }

        return anomalies;
    }

    // ========== HELPER METHODS ==========

    private Map<String, BigDecimal> calculateSourceDistribution(List<IncomeEntity> incomes) {
        Map<String, BigDecimal> distribution = new HashMap<>();

        for (IncomeEntity income : incomes) {
            String sourceType = income.getSourceType() != null ? income.getSourceType() : "UNKNOWN";
            distribution.merge(sourceType, income.getAmount(), BigDecimal::add);
        }

        return distribution;
    }

    private double calculateStabilityScore(List<IncomeEntity> incomes) {
        if (incomes.isEmpty())
            return 0.0;

        // Factors affecting stability:
        // 1. Consistency of income (low variance = high stability)
        // 2. Presence of recurring income
        // 3. Number of income sources (diversification)

        BigDecimal avgAmount = incomes.stream()
                .map(IncomeEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(incomes.size()), 2, RoundingMode.HALF_UP);

        double stdDev = calculateStandardDeviation(incomes, avgAmount);
        double coefficientOfVariation = avgAmount.doubleValue() > 0 ? stdDev / avgAmount.doubleValue() : 1.0;

        // Lower CV = higher stability
        double consistencyScore = Math.max(0, 100 - (coefficientOfVariation * 100));

        // Recurring income bonus
        long recurringCount = incomes.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsRecurring()))
                .count();
        double recurringBonus = (recurringCount * 10.0) / incomes.size();

        // Diversification bonus (capped at 20)
        long uniqueSources = incomes.stream()
                .map(IncomeEntity::getSourceType)
                .distinct()
                .count();
        double diversificationBonus = Math.min(20, uniqueSources * 5);

        double totalScore = consistencyScore + recurringBonus + diversificationBonus;
        return Math.min(100, totalScore);
    }

    private BigDecimal calculateAverageMonthlyIncome(List<IncomeEntity> incomes) {
        Map<YearMonth, BigDecimal> monthlyIncomes = groupByMonth(incomes);

        if (monthlyIncomes.isEmpty())
            return BigDecimal.ZERO;

        BigDecimal total = monthlyIncomes.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(new BigDecimal(monthlyIncomes.size()), 2, RoundingMode.HALF_UP);
    }

    private Map<YearMonth, BigDecimal> groupByMonth(List<IncomeEntity> incomes) {
        Map<YearMonth, BigDecimal> monthlyIncomes = new HashMap<>();

        for (IncomeEntity income : incomes) {
            YearMonth month = YearMonth.from(income.getDate());
            monthlyIncomes.merge(month, income.getAmount(), BigDecimal::add);
        }

        return monthlyIncomes;
    }

    private String findPrimarySource(List<IncomeEntity> incomes) {
        Map<String, BigDecimal> sourceDistribution = calculateSourceDistribution(incomes);

        return sourceDistribution.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("UNKNOWN");
    }

    private String calculateMonthlyTrend(List<IncomeEntity> incomes) {
        Map<YearMonth, BigDecimal> monthlyIncomes = groupByMonth(incomes);

        if (monthlyIncomes.size() < 2)
            return "STABLE";

        List<YearMonth> sortedMonths = monthlyIncomes.keySet().stream()
                .sorted()
                .collect(Collectors.toList());

        BigDecimal firstHalfAvg = calculateAverageForMonths(monthlyIncomes,
                sortedMonths.subList(0, sortedMonths.size() / 2));
        BigDecimal secondHalfAvg = calculateAverageForMonths(monthlyIncomes,
                sortedMonths.subList(sortedMonths.size() / 2, sortedMonths.size()));

        double changePercent = calculateDeviation(secondHalfAvg, firstHalfAvg);

        if (changePercent > 10)
            return "INCREASING";
        if (changePercent < -10)
            return "DECREASING";
        return "STABLE";
    }

    private BigDecimal calculateAverageForMonths(Map<YearMonth, BigDecimal> monthlyIncomes,
            List<YearMonth> months) {
        BigDecimal total = months.stream()
                .map(monthlyIncomes::get)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return months.isEmpty() ? BigDecimal.ZERO
                : total.divide(new BigDecimal(months.size()), 2, RoundingMode.HALF_UP);
    }

    private double calculateStandardDeviation(List<IncomeEntity> incomes, BigDecimal mean) {
        double variance = incomes.stream()
                .mapToDouble(i -> {
                    double diff = i.getAmount().subtract(mean).doubleValue();
                    return diff * diff;
                })
                .average()
                .orElse(0);

        return Math.sqrt(variance);
    }

    private double calculateDeviation(BigDecimal actual, BigDecimal expected) {
        if (expected.compareTo(BigDecimal.ZERO) == 0)
            return 0;

        return actual.subtract(expected)
                .divide(expected, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal(100))
                .doubleValue();
    }

    // ========== INNER CLASSES FOR RESPONSE DTOs ==========

    @Data
    @Builder
    public static class IncomePatternAnalysis {
        private BigDecimal totalIncome;
        private BigDecimal averageMonthlyIncome;
        private Double stabilityScore;
        private Integer incomeSourceCount;
        private Map<String, BigDecimal> sourceDistribution;
        private Boolean hasRecurringIncome;
        private String primaryIncomeSource;
        private String monthlyTrend; // INCREASING, DECREASING, STABLE
    }

    @Data
    @Builder
    public static class IncomeAnomaly {
        private Long incomeId;
        private BigDecimal amount;
        private LocalDate date;
        private String source;
        private BigDecimal expectedAmount;
        private Double deviationPercentage;
        private String anomalyType;
    }
}
