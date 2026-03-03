package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.dto.CategoryAnalyticsDTO;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.SpendingAnalyticsEntity;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.SpendingAnalyticsRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final ExpenseRepository expenseRepository;
    private final SpendingAnalyticsRepository analyticsRepository;
    private final ProfileServices profileServices;

    /**
     * Analyze monthly spending for the current user
     */
    public Map<String, CategoryAnalyticsDTO> analyzeMonthlySpending(LocalDate month) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        YearMonth yearMonth = YearMonth.from(month);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();

        List<ExpenseEntity> expenses = expenseRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        return analyzeExpensesByCategory(expenses, startDate, endDate, "MONTHLY");
    }

    /**
     * Analyze expenses grouped by category
     */
    private Map<String, CategoryAnalyticsDTO> analyzeExpensesByCategory(
            List<ExpenseEntity> expenses, LocalDate startDate, LocalDate endDate, String period) {

        Map<CategoryEntity, List<ExpenseEntity>> groupedByCategory = expenses.stream()
                .collect(Collectors.groupingBy(ExpenseEntity::getCategory));

        BigDecimal totalSpending = expenses.stream()
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, CategoryAnalyticsDTO> result = new HashMap<>();

        for (Map.Entry<CategoryEntity, List<ExpenseEntity>> entry : groupedByCategory.entrySet()) {
            CategoryEntity category = entry.getKey();
            List<ExpenseEntity> categoryExpenses = entry.getValue();

            BigDecimal categoryTotal = categoryExpenses.stream()
                    .map(ExpenseEntity::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal average = categoryTotal.divide(
                    BigDecimal.valueOf(categoryExpenses.size()), 2, RoundingMode.HALF_UP);

            BigDecimal percentageOfTotal = totalSpending.compareTo(BigDecimal.ZERO) > 0
                    ? categoryTotal.divide(totalSpending, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            CategoryAnalyticsDTO dto = CategoryAnalyticsDTO.builder()
                    .categoryId(category.getId())
                    .categoryName(category.getName())
                    .period(period)
                    .periodStart(startDate)
                    .periodEnd(endDate)
                    .totalAmount(categoryTotal)
                    .transactionCount(categoryExpenses.size())
                    .averageTransaction(average)
                    .percentageOfTotal(percentageOfTotal)
                    .build();

            result.put(category.getName(), dto);
        }

        return result;
    }

    /**
     * Detect spending anomalies for current user
     */
    public List<Map<String, Object>> detectSpendingAnomalies() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<Map<String, Object>> anomalies = new ArrayList<>();

        // Get current month expenses
        LocalDate now = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(now);
        LocalDate startDate = currentMonth.atDay(1);
        LocalDate endDate = currentMonth.atEndOfMonth();

        List<ExpenseEntity> currentExpenses = expenseRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        Map<CategoryEntity, List<ExpenseEntity>> currentByCategory = currentExpenses.stream()
                .collect(Collectors.groupingBy(ExpenseEntity::getCategory));

        // Compare with 3-month average
        for (Map.Entry<CategoryEntity, List<ExpenseEntity>> entry : currentByCategory.entrySet()) {
            CategoryEntity category = entry.getKey();
            BigDecimal currentTotal = entry.getValue().stream()
                    .map(ExpenseEntity::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal threeMonthAverage = calculateAverageSpending(profile.getId(), category.getId(), 3);

            if (threeMonthAverage.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal percentageChange = currentTotal.subtract(threeMonthAverage)
                        .divide(threeMonthAverage, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));

                // Flag if spending is 50% or more above average
                if (percentageChange.compareTo(BigDecimal.valueOf(50)) >= 0) {
                    Map<String, Object> anomaly = new HashMap<>();
                    anomaly.put("categoryId", category.getId());
                    anomaly.put("categoryName", category.getName());
                    anomaly.put("currentAmount", currentTotal);
                    anomaly.put("averageAmount", threeMonthAverage);
                    anomaly.put("percentageChange", percentageChange);
                    anomaly.put("type", "OVERSPENDING");
                    anomalies.add(anomaly);
                }
            }
        }

        return anomalies;
    }

    /**
     * Calculate average spending for a category over N months
     */
    public BigDecimal calculateAverageSpending(Long profileId, Long categoryId, int months) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(months);

        List<ExpenseEntity> expenses = expenseRepository.findByProfileIdAndDateBetween(
                profileId, startDate, endDate);

        BigDecimal total = expenses.stream()
                .filter(e -> e.getCategory().getId().equals(categoryId))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate total monthly spending trend over time
     */
    public Map<String, Object> calculateMonthlySpendingTrend(int months) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        Map<String, Object> trendData = new HashMap<>();
        List<Map<String, Object>> monthlyData = new ArrayList<>();

        LocalDate endDate = LocalDate.now();

        for (int i = 0; i < months; i++) {
            YearMonth month = YearMonth.from(endDate.minusMonths(i));
            LocalDate monthStart = month.atDay(1);
            LocalDate monthEnd = month.atEndOfMonth();

            List<ExpenseEntity> expenses = expenseRepository.findByProfileIdAndDateBetween(
                    profile.getId(), monthStart, monthEnd);

            BigDecimal monthTotal = expenses.stream()
                    .map(ExpenseEntity::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> monthData = new HashMap<>();
            monthData.put("month", month.toString());
            monthData.put("amount", monthTotal);
            monthlyData.add(0, monthData); // Add to beginning for chronological order
        }

        trendData.put("monthlyData", monthlyData);
        trendData.put("trend", determineTrend(monthlyData));

        return trendData;
    }

    /**
     * Calculate category trends over time
     */
    public Map<String, Object> calculateCategoryTrends(Long categoryId, int months) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        Map<String, Object> trendData = new HashMap<>();
        List<Map<String, Object>> monthlyData = new ArrayList<>();

        LocalDate endDate = LocalDate.now();

        for (int i = 0; i < months; i++) {
            YearMonth month = YearMonth.from(endDate.minusMonths(i));
            LocalDate monthStart = month.atDay(1);
            LocalDate monthEnd = month.atEndOfMonth();

            List<ExpenseEntity> expenses = expenseRepository.findByProfileIdAndDateBetween(
                    profile.getId(), monthStart, monthEnd);

            BigDecimal monthTotal = expenses.stream()
                    .filter(e -> e.getCategory().getId().equals(categoryId))
                    .map(ExpenseEntity::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> monthData = new HashMap<>();
            monthData.put("month", month.toString());
            monthData.put("amount", monthTotal);
            monthlyData.add(0, monthData); // Add to beginning for chronological order
        }

        trendData.put("monthlyData", monthlyData);
        trendData.put("trend", determineTrend(monthlyData));

        return trendData;
    }

    /**
     * Determine if trend is increasing, decreasing, or stable
     */
    private String determineTrend(List<Map<String, Object>> monthlyData) {
        if (monthlyData.size() < 2) {
            return "STABLE";
        }

        int increasing = 0;
        int decreasing = 0;

        for (int i = 1; i < monthlyData.size(); i++) {
            BigDecimal current = (BigDecimal) monthlyData.get(i).get("amount");
            BigDecimal previous = (BigDecimal) monthlyData.get(i - 1).get("amount");

            if (current.compareTo(previous) > 0) {
                increasing++;
            } else if (current.compareTo(previous) < 0) {
                decreasing++;
            }
        }

        if (increasing > decreasing * 1.5) {
            return "INCREASING";
        } else if (decreasing > increasing * 1.5) {
            return "DECREASING";
        } else {
            return "STABLE";
        }
    }

    /**
     * Compare spending between two periods
     */
    public Map<String, Object> compareSpendingPeriods(LocalDate period1Start, LocalDate period1End,
            LocalDate period2Start, LocalDate period2End) {
        ProfileEntity profile = profileServices.getCurrentProfile();

        List<ExpenseEntity> period1Expenses = expenseRepository.findByProfileIdAndDateBetween(
                profile.getId(), period1Start, period1End);

        List<ExpenseEntity> period2Expenses = expenseRepository.findByProfileIdAndDateBetween(
                profile.getId(), period2Start, period2End);

        BigDecimal period1Total = period1Expenses.stream()
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal period2Total = period2Expenses.stream()
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal difference = period2Total.subtract(period1Total);
        BigDecimal percentageChange = period1Total.compareTo(BigDecimal.ZERO) > 0
                ? difference.divide(period1Total, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;

        Map<String, Object> comparison = new HashMap<>();
        comparison.put("period1Total", period1Total);
        comparison.put("period2Total", period2Total);
        comparison.put("difference", difference);
        comparison.put("percentageChange", percentageChange);
        comparison.put("period1Count", period1Expenses.size());
        comparison.put("period2Count", period2Expenses.size());

        return comparison;
    }

    /**
     * Generate high-level spending insights
     */
    public List<String> generateSpendingInsights() {
        List<String> insights = new ArrayList<>();

        // Current month analysis
        YearMonth currentMonth = YearMonth.now();
        Map<String, CategoryAnalyticsDTO> monthlyAnalysis = analyzeMonthlySpending(currentMonth.atDay(1));

        if (!monthlyAnalysis.isEmpty()) {
            // Find top spending category
            CategoryAnalyticsDTO topCategory = monthlyAnalysis.values().stream()
                    .max(Comparator.comparing(CategoryAnalyticsDTO::getTotalAmount))
                    .orElse(null);

            if (topCategory != null) {
                insights.add(String.format("Your highest spending this month is in %s (₹%.2f, %.1f%% of total)",
                        topCategory.getCategoryName(),
                        topCategory.getTotalAmount(),
                        topCategory.getPercentageOfTotal()));
            }
        }

        // Detect anomalies
        List<Map<String, Object>> anomalies = detectSpendingAnomalies();
        for (Map<String, Object> anomaly : anomalies) {
            insights.add(String.format("⚠️ Your %s spending is %.0f%% higher than your 3-month average",
                    anomaly.get("categoryName"),
                    anomaly.get("percentageChange")));
        }

        return insights;
    }

    /**
     * Save analytics to database for caching
     */
    public void saveAnalytics(SpendingAnalyticsEntity analytics) {
        analyticsRepository.save(analytics);
    }

    /**
     * Get cached analytics or compute if not available
     */
    public List<SpendingAnalyticsEntity> getOrComputeMonthlyAnalytics(LocalDate month) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        YearMonth yearMonth = YearMonth.from(month);
        LocalDate startDate = yearMonth.atDay(1);

        List<SpendingAnalyticsEntity> cached = analyticsRepository
                .findByProfileIdAndPeriodAndPeriodStartBetweenOrderByPeriodStartDesc(
                        profile.getId(), "MONTHLY", startDate, startDate);

        if (!cached.isEmpty()) {
            return cached;
        }

        // Compute and cache
        Map<String, CategoryAnalyticsDTO> analysis = analyzeMonthlySpending(month);
        List<SpendingAnalyticsEntity> entities = new ArrayList<>();

        for (CategoryAnalyticsDTO dto : analysis.values()) {
            SpendingAnalyticsEntity entity = SpendingAnalyticsEntity.builder()
                    .profile(profile)
                    .category(null) // Would need to fetch category entity
                    .period("MONTHLY")
                    .periodStart(dto.getPeriodStart())
                    .periodEnd(dto.getPeriodEnd())
                    .totalAmount(dto.getTotalAmount())
                    .transactionCount(dto.getTransactionCount())
                    .averageTransaction(dto.getAverageTransaction())
                    .comparisonToPrevious(dto.getComparisonToPrevious())
                    .build();

            entities.add(analyticsRepository.save(entity));
        }

        return entities;
    }
}
