package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.IncomeRepository;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * Service for detecting and managing recurring transactions
 * Provides ML-ready insights for recurring income and expense patterns
 */
@Service
@AllArgsConstructor
public class RecurringTransactionService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final ProfileServices profileServices;

    /**
     * Detect recurring expenses based on pattern analysis
     * Analyzes transaction history to identify recurring patterns
     */
    public List<RecurringExpensePattern> detectRecurringExpenses(Long profileId) {
        ProfileEntity profile = profileServices.getProfileById(profileId);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6); // Analyze last 6 months

        List<ExpenseEntity> expenses = expenseRepository.findByProfileIdAndDateBetween(
                profile.getId(), startDate, endDate);

        // Group expenses by name and category
        Map<String, List<ExpenseEntity>> groupedExpenses = expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getName() + "_" + (e.getCategory() != null ? e.getCategory().getId() : "0")));

        List<RecurringExpensePattern> patterns = new ArrayList<>();

        for (Map.Entry<String, List<ExpenseEntity>> entry : groupedExpenses.entrySet()) {
            List<ExpenseEntity> group = entry.getValue();

            // Need at least 3 occurrences to detect a pattern
            if (group.size() >= 3) {
                RecurringExpensePattern pattern = analyzeExpensePattern(group);
                if (pattern != null && pattern.getConfidenceScore() > 0.6) {
                    patterns.add(pattern);
                }
            }
        }

        return patterns;
    }

    /**
     * Get upcoming recurring expenses for the next N days
     */
    public List<UpcomingRecurringExpense> getUpcomingRecurringExpenses(Long profileId, int daysAhead) {
        ProfileEntity profile = profileServices.getProfileById(profileId);
        LocalDate today = LocalDate.now();
        LocalDate futureDate = today.plusDays(daysAhead);

        // Get expenses marked as recurring with next due date
        List<ExpenseEntity> recurringExpenses = expenseRepository.findByProfileIdAndIsRecurringAndNextDueDateBetween(
                profile.getId(), true, today, futureDate);

        return recurringExpenses.stream()
                .map(this::toUpcomingExpense)
                .collect(Collectors.toList());
    }

    /**
     * Detect missed recurring payments
     */
    public List<MissedRecurringPayment> detectMissedRecurringPayments(Long profileId) {
        ProfileEntity profile = profileServices.getProfileById(profileId);
        LocalDate today = LocalDate.now();

        // Get recurring expenses with past due dates
        List<ExpenseEntity> overdueExpenses = expenseRepository.findByProfileIdAndIsRecurringAndNextDueDateBefore(
                profile.getId(), true, today);

        return overdueExpenses.stream()
                .map(this::toMissedPayment)
                .collect(Collectors.toList());
    }

    /**
     * Suggest marking transactions as recurring
     */
    public List<RecurringSuggestion> suggestRecurringExpenseSetup(Long profileId) {
        List<RecurringExpensePattern> patterns = detectRecurringExpenses(profileId);

        return patterns.stream()
                .filter(p -> p.getConfidenceScore() > 0.75) // High confidence suggestions
                .map(this::toRecurringSuggestion)
                .collect(Collectors.toList());
    }

    // ========== HELPER METHODS ==========

    private RecurringExpensePattern analyzeExpensePattern(List<ExpenseEntity> expenses) {
        if (expenses.size() < 3)
            return null;

        // Sort by date
        expenses.sort((a, b) -> a.getDate().compareTo(b.getDate()));

        // Calculate intervals between transactions
        List<Long> intervals = new ArrayList<>();
        for (int i = 1; i < expenses.size(); i++) {
            long daysBetween = ChronoUnit.DAYS.between(
                    expenses.get(i - 1).getDate(),
                    expenses.get(i).getDate());
            intervals.add(daysBetween);
        }

        // Calculate average interval and standard deviation
        double avgInterval = intervals.stream().mapToLong(Long::longValue).average().orElse(0);
        double stdDev = calculateStandardDeviation(intervals, avgInterval);

        // Determine frequency and confidence
        String frequency = determineFrequency(avgInterval);
        double confidenceScore = calculateConfidenceScore(intervals, avgInterval, stdDev);

        // Calculate average amount
        BigDecimal avgAmount = expenses.stream()
                .map(ExpenseEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(expenses.size()), 2, java.math.RoundingMode.HALF_UP);

        // Predict next date
        LocalDate lastDate = expenses.get(expenses.size() - 1).getDate();
        LocalDate nextDate = lastDate.plusDays((long) avgInterval);

        return RecurringExpensePattern.builder()
                .expenseName(expenses.get(0).getName())
                .categoryId(expenses.get(0).getCategory() != null ? expenses.get(0).getCategory().getId() : null)
                .frequency(frequency)
                .averageAmount(avgAmount)
                .averageIntervalDays((int) avgInterval)
                .occurrenceCount(expenses.size())
                .confidenceScore(confidenceScore)
                .predictedNextDate(nextDate)
                .build();
    }

    private double calculateStandardDeviation(List<Long> values, double mean) {
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0);
        return Math.sqrt(variance);
    }

    private String determineFrequency(double avgInterval) {
        if (avgInterval <= 1.5)
            return "DAILY";
        if (avgInterval <= 8)
            return "WEEKLY";
        if (avgInterval <= 16)
            return "BIWEEKLY";
        if (avgInterval <= 32)
            return "MONTHLY";
        if (avgInterval <= 95)
            return "QUARTERLY";
        return "YEARLY";
    }

    private double calculateConfidenceScore(List<Long> intervals, double avgInterval, double stdDev) {
        // Lower standard deviation = higher confidence
        double variationCoefficient = stdDev / avgInterval;

        // Confidence decreases as variation increases
        if (variationCoefficient < 0.1)
            return 0.95;
        if (variationCoefficient < 0.2)
            return 0.85;
        if (variationCoefficient < 0.3)
            return 0.75;
        if (variationCoefficient < 0.5)
            return 0.65;
        return 0.5;
    }

    private UpcomingRecurringExpense toUpcomingExpense(ExpenseEntity expense) {
        long daysUntilDue = ChronoUnit.DAYS.between(LocalDate.now(), expense.getNextDueDate());

        return UpcomingRecurringExpense.builder()
                .expenseId(expense.getId())
                .name(expense.getName())
                .amount(expense.getAmount())
                .dueDate(expense.getNextDueDate())
                .daysUntilDue((int) daysUntilDue)
                .frequency(expense.getFrequency())
                .categoryName(expense.getCategory() != null ? expense.getCategory().getName() : "N/A")
                .build();
    }

    private MissedRecurringPayment toMissedPayment(ExpenseEntity expense) {
        long daysOverdue = ChronoUnit.DAYS.between(expense.getNextDueDate(), LocalDate.now());

        return MissedRecurringPayment.builder()
                .expenseId(expense.getId())
                .name(expense.getName())
                .amount(expense.getAmount())
                .dueDate(expense.getNextDueDate())
                .daysOverdue((int) daysOverdue)
                .frequency(expense.getFrequency())
                .categoryName(expense.getCategory() != null ? expense.getCategory().getName() : "N/A")
                .build();
    }

    private RecurringSuggestion toRecurringSuggestion(RecurringExpensePattern pattern) {
        return RecurringSuggestion.builder()
                .expenseName(pattern.getExpenseName())
                .suggestedFrequency(pattern.getFrequency())
                .averageAmount(pattern.getAverageAmount())
                .confidenceScore(pattern.getConfidenceScore())
                .occurrenceCount(pattern.getOccurrenceCount())
                .predictedNextDate(pattern.getPredictedNextDate())
                .build();
    }

    // ========== INNER CLASSES FOR RESPONSE DTOs ==========

    @Data
    @Builder
    public static class RecurringExpensePattern {
        private String expenseName;
        private Long categoryId;
        private String frequency;
        private BigDecimal averageAmount;
        private Integer averageIntervalDays;
        private Integer occurrenceCount;
        private Double confidenceScore;
        private LocalDate predictedNextDate;
    }

    @Data
    @Builder
    public static class UpcomingRecurringExpense {
        private Long expenseId;
        private String name;
        private BigDecimal amount;
        private LocalDate dueDate;
        private Integer daysUntilDue;
        private String frequency;
        private String categoryName;
    }

    @Data
    @Builder
    public static class MissedRecurringPayment {
        private Long expenseId;
        private String name;
        private BigDecimal amount;
        private LocalDate dueDate;
        private Integer daysOverdue;
        private String frequency;
        private String categoryName;
    }

    @Data
    @Builder
    public static class RecurringSuggestion {
        private String expenseName;
        private String suggestedFrequency;
        private BigDecimal averageAmount;
        private Double confidenceScore;
        private Integer occurrenceCount;
        private LocalDate predictedNextDate;
    }
}
