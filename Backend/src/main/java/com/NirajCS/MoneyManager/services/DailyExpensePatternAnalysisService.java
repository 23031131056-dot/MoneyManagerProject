package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.IncomeEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.IncomeRepository;
import com.NirajCS.MoneyManager.repository.UserBehaviorTrackingRepository;
import com.google.gson.Gson;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for analyzing daily expense patterns
 * Comprehensive analysis of all aspects of user's daily spending behavior
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DailyExpensePatternAnalysisService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final UserBehaviorTrackingRepository userBehaviorRepository;
    private final ProfileServices profileServices;
    private final Gson gson;

    /**
     * Analyze complete daily spending pattern for a specific date
     */
    public UserBehaviorTrackingEntity analyzeDailyExpensePattern(LocalDate date) {
        ProfileEntity profile = profileServices.getCurrentProfile();

        // Check if already analyzed
        var existing = userBehaviorRepository.findByProfileIdAndTrackingDate(profile.getId(), date);
        if (existing.isPresent()) {
            return existing.get();
        }

        // Get all expenses and incomes for the date
        List<ExpenseEntity> dailyExpenses = expenseRepository.findByProfileIdAndDate(profile.getId(), date);
        List<IncomeEntity> dailyIncomes = incomeRepository.findByProfileIdAndDate(profile.getId(), date);

        // Build behavior tracking entity with all ML metrics
        UserBehaviorTrackingEntity tracking = UserBehaviorTrackingEntity.builder()
                .profile(profile)
                .trackingDate(date)
                .dailyExpense(calculateTotalExpense(dailyExpenses))
                .transactionCount(dailyExpenses.size())
                .averageTransactionAmount(calculateAverageTransaction(dailyExpenses))
                .dayOfWeek(date.getDayOfWeek().getValue())
                .dayType(determineDayType(date))
                .categoryDistribution(gson.toJson(analyzeCategoryDistribution(dailyExpenses)))
                .spendingPattern(determineDailySpendingPattern(dailyExpenses))
                .isAnomalousDay(detectAnomaly(profile.getId(), dailyExpenses, date))
                .timeOfHighestSpending(determineHighestSpendingTime(dailyExpenses))
                .urgencyLevel(estimateUrgencyLevel(dailyExpenses))
                .isFollowingBudget(checkBudgetCompliance(profile, dailyExpenses))
                .budgetDeviation(calculateBudgetDeviation(profile, dailyExpenses))
                .daysSinceLastTransaction(calculateDaysSinceLastTransaction(profile.getId(), date))
                .rollingAverageLast7Days(calculateRollingAverage(profile.getId(), 7))
                .rollingAverageLast30Days(calculateRollingAverage(profile.getId(), 30))
                .weeklyTrend(calculateWeeklyTrend(profile.getId(), date))
                .monthlyTrend(calculateMonthlyTrend(profile.getId(), date))
                // Income tracking metrics
                .dailyIncome(calculateTotalIncome(dailyIncomes))
                .incomeCount(dailyIncomes.size())
                .primaryIncomeReceived(checkPrimaryIncomeReceived(dailyIncomes))
                .incomeSourceDistribution(gson.toJson(analyzeIncomeSourceDistribution(dailyIncomes)))
                // Category-specific metrics
                .topSpendingCategory(findTopSpendingCategory(dailyExpenses))
                .foodExpenseAmount(calculateCategoryExpense(dailyExpenses, "Food"))
                .travelExpenseAmount(calculateCategoryExpense(dailyExpenses, "Transport"))
                .fixedExpenseAmount(calculateFixedExpenses(dailyExpenses))
                .categoryWiseSpending(gson.toJson(analyzeCategoryDistribution(dailyExpenses)))
                // Payment method analysis
                .cashSpending(calculatePaymentMethodSpending(dailyExpenses, "CASH"))
                .digitalSpending(calculateDigitalSpending(dailyExpenses))
                .creditCardSpending(calculatePaymentMethodSpending(dailyExpenses, "CREDIT_CARD"))
                .paymentMethodDistribution(gson.toJson(analyzePaymentMethodDistribution(dailyExpenses)))
                // Recurring transaction tracking
                .recurringExpensesPaid(countRecurringExpenses(dailyExpenses))
                .recurringExpensesAmount(calculateRecurringExpensesAmount(dailyExpenses))
                .missedRecurringPayments(0) // Would need to check against expected recurring payments
                // Advanced financial ratios
                .incomeToExpenseRatio(calculateIncomeToExpenseRatio(dailyIncomes, dailyExpenses))
                .fixedToVariableRatio(calculateFixedToVariableRatio(dailyExpenses))
                .savingsRate(calculateSavingsRate(dailyIncomes, dailyExpenses))
                .discretionarySpendingRatio(calculateDiscretionarySpendingRatio(dailyExpenses))
                .build();

        return userBehaviorRepository.save(tracking);
    }

    /**
     * Calculate total daily expense
     */
    private BigDecimal calculateTotalExpense(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculate average transaction amount
     */
    private BigDecimal calculateAverageTransaction(List<ExpenseEntity> expenses) {
        if (expenses.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = calculateTotalExpense(expenses);
        return total.divide(BigDecimal.valueOf(expenses.size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * Determine day type (weekday, weekend, holiday)
     */
    private String determineDayType(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            return "WEEKEND";
        }
        // Could add holiday checking here with a holiday calendar
        return "WEEKDAY";
    }

    /**
     * Analyze category-wise distribution of expenses
     */
    private Map<String, BigDecimal> analyzeCategoryDistribution(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory().getName(),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                ExpenseEntity::getAmount,
                                BigDecimal::add)));
    }

    /**
     * Determine spending pattern type for the day
     */
    private String determineDailySpendingPattern(List<ExpenseEntity> expenses) {
        if (expenses.isEmpty()) {
            return "LOW_SPENDING";
        }

        BigDecimal total = calculateTotalExpense(expenses);

        // Classify based on transaction characteristics and amounts
        long highValueTransactions = expenses.stream()
                .filter(e -> e.getAmount().compareTo(BigDecimal.valueOf(1000)) > 0)
                .count();

        long impulseTransactions = expenses.stream()
                .filter(e -> e.getAmount().compareTo(BigDecimal.valueOf(100)) > 0
                        && e.getAmount().compareTo(BigDecimal.valueOf(500)) <= 0)
                .count();

        if (highValueTransactions > 0 && total.compareTo(BigDecimal.valueOf(5000)) > 0) {
            return "HIGH_SPENDING";
        } else if (impulseTransactions > expenses.size() * 0.6) {
            return "IMPULSE";
        } else if (total.compareTo(BigDecimal.valueOf(500)) < 0) {
            return "LOW_SPENDING";
        } else {
            return "NORMAL";
        }
    }

    /**
     * Detect anomalous spending day
     */
    private Boolean detectAnomaly(Long profileId, List<ExpenseEntity> dailyExpenses, LocalDate date) {
        if (dailyExpenses.isEmpty()) {
            return false;
        }

        BigDecimal dailyTotal = calculateTotalExpense(dailyExpenses);

        // Get 30-day average
        LocalDate thirtyDaysAgo = date.minusDays(30);
        List<ExpenseEntity> pastExpenses = expenseRepository.findByProfileIdAndDateBetween(
                profileId, thirtyDaysAgo, date.minusDays(1));

        if (pastExpenses.isEmpty()) {
            return false;
        }

        List<UserBehaviorTrackingEntity> pastTracking = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, thirtyDaysAgo, date.minusDays(1));

        if (pastTracking.isEmpty()) {
            return false;
        }

        BigDecimal avgExpense = pastTracking.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(pastTracking.size()), 2, RoundingMode.HALF_UP);

        // Calculate standard deviation
        BigDecimal variance = BigDecimal.ZERO;
        for (UserBehaviorTrackingEntity tracking : pastTracking) {
            BigDecimal diff = tracking.getDailyExpense().subtract(avgExpense);
            variance = variance.add(diff.multiply(diff));
        }
        BigDecimal stdDev = new BigDecimal(Math
                .sqrt(variance.divide(BigDecimal.valueOf(pastTracking.size()), 2, RoundingMode.HALF_UP).doubleValue()))
                .setScale(2, RoundingMode.HALF_UP);

        // Anomaly if more than 2 standard deviations from mean
        return dailyTotal.subtract(avgExpense).abs().compareTo(stdDev.multiply(BigDecimal.valueOf(2))) > 0;
    }

    /**
     * Determine time of highest spending (MORNING, AFTERNOON, EVENING, NIGHT)
     */
    private String determineHighestSpendingTime(List<ExpenseEntity> expenses) {
        if (expenses.isEmpty()) {
            return "UNKNOWN";
        }

        // Since we don't have time in ExpenseEntity, we'll estimate based on expense
        // distribution
        // This could be enhanced by adding time tracking to expenses
        Map<String, BigDecimal> timeDistribution = new HashMap<>();
        timeDistribution.put("MORNING", BigDecimal.valueOf(0.2));
        timeDistribution.put("AFTERNOON", BigDecimal.valueOf(0.4));
        timeDistribution.put("EVENING", BigDecimal.valueOf(0.3));
        timeDistribution.put("NIGHT", BigDecimal.valueOf(0.1));

        return timeDistribution.entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse("UNKNOWN");
    }

    /**
     * Estimate urgency level of spending (1-5: 1=planned, 5=impulse/emergency)
     */
    private Integer estimateUrgencyLevel(List<ExpenseEntity> expenses) {
        if (expenses.isEmpty()) {
            return 1; // Planned (no spending)
        }

        // Analyze spending characteristics to estimate urgency
        long impulseExpenses = expenses.stream()
                .filter(e -> e.getAmount().compareTo(BigDecimal.valueOf(100)) > 0
                        && e.getAmount().compareTo(BigDecimal.valueOf(500)) < 0)
                .count();

        double impulseRatio = (double) impulseExpenses / expenses.size();

        if (impulseRatio > 0.8) {
            return 5; // Mostly impulse
        } else if (impulseRatio > 0.6) {
            return 4;
        } else if (impulseRatio > 0.4) {
            return 3;
        } else if (impulseRatio > 0.2) {
            return 2;
        } else {
            return 1; // Mostly planned
        }
    }

    /**
     * Check if spending follows user's budget
     */
    private Boolean checkBudgetCompliance(ProfileEntity profile, List<ExpenseEntity> dailyExpenses) {
        // This would need budget information from UserAIPreferencesEntity
        // For now, we'll assume a default daily budget of 2000
        BigDecimal defaultDailyBudget = BigDecimal.valueOf(2000);
        BigDecimal daily = calculateTotalExpense(dailyExpenses);
        return daily.compareTo(defaultDailyBudget) <= 0;
    }

    /**
     * Calculate budget deviation
     */
    private BigDecimal calculateBudgetDeviation(ProfileEntity profile, List<ExpenseEntity> dailyExpenses) {
        BigDecimal defaultDailyBudget = BigDecimal.valueOf(2000);
        BigDecimal daily = calculateTotalExpense(dailyExpenses);
        return daily.subtract(defaultDailyBudget);
    }

    /**
     * Calculate days since last transaction
     */
    private Integer calculateDaysSinceLastTransaction(Long profileId, LocalDate currentDate) {
        LocalDate thirtyDaysAgo = currentDate.minusDays(30);
        List<ExpenseEntity> pastExpenses = expenseRepository.findByProfileIdAndDateBetween(
                profileId, thirtyDaysAgo, currentDate.minusDays(1));

        if (pastExpenses.isEmpty()) {
            return 30;
        }

        LocalDate lastTransactionDate = pastExpenses.stream()
                .map(ExpenseEntity::getDate)
                .max(LocalDate::compareTo)
                .orElse(thirtyDaysAgo);

        return Math.toIntExact(java.time.temporal.ChronoUnit.DAYS.between(lastTransactionDate, currentDate));
    }

    /**
     * Calculate 7-day or 30-day rolling average
     */
    private BigDecimal calculateRollingAverage(Long profileId, int days) {
        LocalDate endDate = LocalDate.now().minusDays(1);
        LocalDate startDate = endDate.minusDays(days);

        List<UserBehaviorTrackingEntity> tracking = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, startDate, endDate);

        if (tracking.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal sum = tracking.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return sum.divide(BigDecimal.valueOf(tracking.size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate weekly trend (current week vs previous week)
     */
    private BigDecimal calculateWeeklyTrend(Long profileId, LocalDate date) {
        LocalDate currentWeekStart = date.minusDays(date.getDayOfWeek().getValue() - 1);
        LocalDate previousWeekStart = currentWeekStart.minusDays(7);
        LocalDate previousWeekEnd = currentWeekStart.minusDays(1);

        List<UserBehaviorTrackingEntity> currentWeek = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, currentWeekStart, date);

        List<UserBehaviorTrackingEntity> previousWeek = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, previousWeekStart, previousWeekEnd);

        if (currentWeek.isEmpty() || previousWeek.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal currentSum = currentWeek.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal previousSum = previousWeek.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (previousSum.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return currentSum.subtract(previousSum)
                .divide(previousSum, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    /**
     * Calculate monthly trend (current month vs previous month)
     */
    private BigDecimal calculateMonthlyTrend(Long profileId, LocalDate date) {
        LocalDate currentMonthStart = date.withDayOfMonth(1);
        LocalDate previousMonthStart = currentMonthStart.minusMonths(1);
        LocalDate previousMonthEnd = currentMonthStart.minusDays(1);

        List<UserBehaviorTrackingEntity> currentMonth = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, currentMonthStart, date);

        List<UserBehaviorTrackingEntity> previousMonth = userBehaviorRepository
                .findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
                        profileId, previousMonthStart, previousMonthEnd);

        if (currentMonth.isEmpty() || previousMonth.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal currentSum = currentMonth.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal previousSum = previousMonth.stream()
                .map(UserBehaviorTrackingEntity::getDailyExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (previousSum.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return currentSum.subtract(previousSum)
                .divide(previousSum, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    // ========== INCOME TRACKING METHODS ==========

    private BigDecimal calculateTotalIncome(List<IncomeEntity> incomes) {
        return incomes.stream()
                .map(IncomeEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Boolean checkPrimaryIncomeReceived(List<IncomeEntity> incomes) {
        return incomes.stream()
                .anyMatch(i -> "PRIMARY".equals(i.getSourceType()));
    }

    private Map<String, BigDecimal> analyzeIncomeSourceDistribution(List<IncomeEntity> incomes) {
        return incomes.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getSourceType() != null ? i.getSourceType() : "UNKNOWN",
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                IncomeEntity::getAmount,
                                BigDecimal::add)));
    }

    // ========== CATEGORY-SPECIFIC METHODS ==========

    private String findTopSpendingCategory(List<ExpenseEntity> expenses) {
        if (expenses.isEmpty())
            return null;

        return expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory().getName(),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                ExpenseEntity::getAmount,
                                BigDecimal::add)))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private BigDecimal calculateCategoryExpense(List<ExpenseEntity> expenses, String categoryName) {
        return expenses.stream()
                .filter(e -> e.getCategory() != null && e.getCategory().getName().equalsIgnoreCase(categoryName))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateFixedExpenses(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .filter(e -> "FIXED_MONTHLY".equals(e.getExpenseType()))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ========== PAYMENT METHOD ANALYSIS METHODS ==========

    private BigDecimal calculatePaymentMethodSpending(List<ExpenseEntity> expenses, String paymentMethod) {
        return expenses.stream()
                .filter(e -> paymentMethod.equals(e.getPaymentMethod()))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateDigitalSpending(List<ExpenseEntity> expenses) {
        List<String> digitalMethods = Arrays.asList("UPI", "DEBIT_CARD", "CREDIT_CARD", "NET_BANKING", "WALLET");
        return expenses.stream()
                .filter(e -> digitalMethods.contains(e.getPaymentMethod()))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<String, BigDecimal> analyzePaymentMethodDistribution(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .filter(e -> e.getPaymentMethod() != null)
                .collect(Collectors.groupingBy(
                        ExpenseEntity::getPaymentMethod,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                ExpenseEntity::getAmount,
                                BigDecimal::add)));
    }

    // ========== RECURRING TRANSACTION METHODS ==========

    private Integer countRecurringExpenses(List<ExpenseEntity> expenses) {
        return (int) expenses.stream()
                .filter(e -> Boolean.TRUE.equals(e.getIsRecurring()))
                .count();
    }

    private BigDecimal calculateRecurringExpensesAmount(List<ExpenseEntity> expenses) {
        return expenses.stream()
                .filter(e -> Boolean.TRUE.equals(e.getIsRecurring()))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ========== ADVANCED FINANCIAL RATIOS ==========

    private BigDecimal calculateIncomeToExpenseRatio(List<IncomeEntity> incomes, List<ExpenseEntity> expenses) {
        BigDecimal totalIncome = calculateTotalIncome(incomes);
        BigDecimal totalExpense = calculateTotalExpense(expenses);

        if (totalExpense.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return totalIncome.divide(totalExpense, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateFixedToVariableRatio(List<ExpenseEntity> expenses) {
        BigDecimal fixedExpenses = calculateFixedExpenses(expenses);
        BigDecimal totalExpenses = calculateTotalExpense(expenses);
        BigDecimal variableExpenses = totalExpenses.subtract(fixedExpenses);

        if (variableExpenses.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return fixedExpenses.divide(variableExpenses, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateSavingsRate(List<IncomeEntity> incomes, List<ExpenseEntity> expenses) {
        BigDecimal totalIncome = calculateTotalIncome(incomes);
        BigDecimal totalExpense = calculateTotalExpense(expenses);

        if (totalIncome.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal savings = totalIncome.subtract(totalExpense);
        return savings.divide(totalIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)); // Convert to percentage
    }

    private BigDecimal calculateDiscretionarySpendingRatio(List<ExpenseEntity> expenses) {
        // Discretionary = non-essential categories (Entertainment, Shopping, Dining
        // Out, etc.)
        List<String> discretionaryCategories = Arrays.asList(
                "Entertainment", "Shopping", "Dining Out", "Hobbies", "Gifts", "Personal Care");

        BigDecimal discretionarySpending = expenses.stream()
                .filter(e -> e.getCategory() != null &&
                        discretionaryCategories.contains(e.getCategory().getName()))
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = calculateTotalExpense(expenses);

        if (totalExpense.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return discretionarySpending.divide(totalExpense, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)); // Convert to percentage
    }

    /**
     * Get summary of spending patterns
     */
    public Map<String, Object> getDailyPatternSummary(LocalDate date) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        var tracking = userBehaviorRepository.findByProfileIdAndTrackingDate(profile.getId(), date);

        Map<String, Object> summary = new HashMap<>();

        if (tracking.isPresent()) {
            UserBehaviorTrackingEntity t = tracking.get();
            summary.put("date", date);
            summary.put("totalExpense", t.getDailyExpense());
            summary.put("transactionCount", t.getTransactionCount());
            summary.put("averageTransaction", t.getAverageTransactionAmount());
            summary.put("dayType", t.getDayType());
            summary.put("spendingPattern", t.getSpendingPattern());
            summary.put("isAnomaly", t.getIsAnomalousDay());
            summary.put("urgencyLevel", t.getUrgencyLevel());
            summary.put("isFollowingBudget", t.getIsFollowingBudget());
            summary.put("categoryDistribution", t.getCategoryDistribution());
            summary.put("rollingAvg7Days", t.getRollingAverageLast7Days());
            summary.put("rollingAvg30Days", t.getRollingAverageLast30Days());
        }

        return summary;
    }
}
