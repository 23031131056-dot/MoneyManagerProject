package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.dto.BudgetAdjustmentDTO;
import com.NirajCS.MoneyManager.dto.BudgetInsightDTO;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.IncomeEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.CategoryRepository;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.IncomeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for generating budget recommendations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetRecommendationService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final CategoryRepository categoryRepository;
    private final ProfileServices profileServices;

    // Category classification for 50-30-20 rule
    private static final Set<String> NEEDS_CATEGORIES = Set.of(
            "Rent", "Home EMI", "Electricity", "Water", "Gas", "Internet",
            "Food", "Groceries", "Transport", "Petrol", "Bus/train/metro",
            "Health insurance", "Doctor visits", "Medicines", "Utilities");

    private static final Set<String> WANTS_CATEGORIES = Set.of(
            "Entertainment", "Shopping", "Eating outside", "Tea/coffee",
            "Snacks", "Cab", "Travel/trips", "Gadgets", "Personal care",
            "Gym", "Subscriptions", "Festivals", "Gifts");

    /**
     * Suggest category-wise budgets based on income
     */
    public Map<String, BigDecimal> suggestCategoryBudgets() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Generating category budget suggestions for user: {}", profile.getId());

        // Get monthly income
        BigDecimal monthlyIncome = calculateMonthlyIncome();

        if (monthlyIncome.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("No income data found for user: {}", profile.getId());
            return new HashMap<>();
        }

        // Apply 50-30-20 rule
        Map<String, BigDecimal> rule50_30_20 = apply50_30_20Rule(monthlyIncome);

        // Get all categories
        List<CategoryEntity> categories = categoryRepository.findByProfileId(profile.getId());
        Map<String, BigDecimal> categoryBudgets = new HashMap<>();

        BigDecimal needsBudget = rule50_30_20.get("needs");
        BigDecimal wantsBudget = rule50_30_20.get("wants");

        // Distribute needs budget
        List<CategoryEntity> needsCategories = categories.stream()
                .filter(c -> NEEDS_CATEGORIES.contains(c.getName()))
                .collect(Collectors.toList());

        distributeBudget(needsCategories, needsBudget, categoryBudgets);

        // Distribute wants budget
        List<CategoryEntity> wantsCategories = categories.stream()
                .filter(c -> WANTS_CATEGORIES.contains(c.getName()))
                .collect(Collectors.toList());

        distributeBudget(wantsCategories, wantsBudget, categoryBudgets);

        return categoryBudgets;
    }

    /**
     * Calculate optimal savings amount
     */
    public BigDecimal calculateOptimalSavings() {
        BigDecimal monthlyIncome = calculateMonthlyIncome();

        // 20% of income for savings
        BigDecimal optimalSavings = monthlyIncome
                .multiply(BigDecimal.valueOf(0.20))
                .setScale(2, RoundingMode.HALF_UP);

        log.info("Optimal savings calculated: ₹{}", optimalSavings);
        return optimalSavings;
    }

    /**
     * Generate budget insights
     */
    public List<BudgetInsightDTO> generateBudgetInsights() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Generating budget insights for user: {}", profile.getId());

        List<BudgetInsightDTO> insights = new ArrayList<>();

        // Get current month spending
        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate endOfMonth = LocalDate.now();

        List<ExpenseEntity> monthExpenses = expenseRepository
                .findByProfileIdAndDateBetween(profile.getId(), startOfMonth, endOfMonth);

        // Group by category
        Map<String, BigDecimal> categorySpending = monthExpenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null ? e.getCategory().getName() : "Other",
                        Collectors.reducing(BigDecimal.ZERO, ExpenseEntity::getAmount, BigDecimal::add)));

        // Get suggested budgets
        Map<String, BigDecimal> suggestedBudgets = suggestCategoryBudgets();

        // Compare actual vs suggested
        for (Map.Entry<String, BigDecimal> entry : categorySpending.entrySet()) {
            String category = entry.getKey();
            BigDecimal actualSpending = entry.getValue();
            BigDecimal suggestedBudget = suggestedBudgets.getOrDefault(category, BigDecimal.ZERO);

            if (suggestedBudget.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal variance = actualSpending.subtract(suggestedBudget);
                double percentageOver = variance.divide(suggestedBudget, 2, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();

                if (percentageOver > 20) {
                    // Overspending
                    insights.add(BudgetInsightDTO.builder()
                            .insightType("OVERSPENDING")
                            .category(category)
                            .title("Overspending Alert")
                            .message(String.format("Your %s spending is %.0f%% over budget", category, percentageOver))
                            .amount(actualSpending)
                            .threshold(suggestedBudget)
                            .severity(percentageOver > 50 ? "HIGH" : "MEDIUM")
                            .actionable(String.format("Reduce %s spending by ₹%.2f to stay on budget",
                                    category, variance))
                            .build());
                } else if (percentageOver < -20) {
                    // Underspending
                    insights.add(BudgetInsightDTO.builder()
                            .insightType("UNDERSPENDING")
                            .category(category)
                            .title("Budget Surplus")
                            .message(String.format("You're spending %.0f%% less than budgeted on %s",
                                    Math.abs(percentageOver), category))
                            .amount(actualSpending)
                            .threshold(suggestedBudget)
                            .severity("LOW")
                            .actionable("Consider reallocating this surplus to savings")
                            .build());
                }
            }
        }

        return insights;
    }

    /**
     * Recommend budget adjustments
     */
    public List<BudgetAdjustmentDTO> recommendAdjustments() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Generating budget adjustment recommendations for user: {}", profile.getId());

        List<BudgetAdjustmentDTO> adjustments = new ArrayList<>();

        // Get current spending patterns
        LocalDate startDate = LocalDate.now().minusMonths(3);
        LocalDate endDate = LocalDate.now();

        List<ExpenseEntity> expenses = expenseRepository
                .findByProfileIdAndDateBetween(profile.getId(), startDate, endDate);

        // Calculate average monthly spending per category
        Map<String, BigDecimal> avgCategorySpending = calculateAverageMonthlySpending(expenses);

        // Get suggested budgets
        Map<String, BigDecimal> suggestedBudgets = suggestCategoryBudgets();

        // Generate adjustments
        for (Map.Entry<String, BigDecimal> entry : avgCategorySpending.entrySet()) {
            String category = entry.getKey();
            BigDecimal currentAvg = entry.getValue();
            BigDecimal suggested = suggestedBudgets.getOrDefault(category, BigDecimal.ZERO);

            if (suggested.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal difference = currentAvg.subtract(suggested);
                double percentage = difference.divide(currentAvg, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();

                if (Math.abs(percentage) > 15) {
                    String adjustmentType = difference.compareTo(BigDecimal.ZERO) > 0 ? "REDUCE" : "INCREASE";
                    int priority = Math.abs(percentage) > 30 ? 1 : (Math.abs(percentage) > 20 ? 2 : 3);

                    adjustments.add(BudgetAdjustmentDTO.builder()
                            .category(category)
                            .adjustmentType(adjustmentType)
                            .currentAmount(currentAvg)
                            .suggestedAmount(suggested)
                            .adjustmentAmount(difference.abs())
                            .adjustmentPercentage(Math.abs(percentage))
                            .reason(generateAdjustmentReason(category, adjustmentType, percentage))
                            .impact(String.format("%s ₹%.2f/month",
                                    adjustmentType.equals("REDUCE") ? "Save" : "Allocate",
                                    difference.abs()))
                            .priority(priority)
                            .build());
                }
            }
        }

        // Sort by priority
        adjustments.sort(Comparator.comparing(BudgetAdjustmentDTO::getPriority));

        return adjustments;
    }

    /**
     * Apply 50-30-20 rule
     */
    public Map<String, BigDecimal> apply50_30_20Rule(BigDecimal income) {
        Map<String, BigDecimal> allocation = new HashMap<>();

        BigDecimal needs = income.multiply(BigDecimal.valueOf(0.50))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal wants = income.multiply(BigDecimal.valueOf(0.30))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal savings = income.multiply(BigDecimal.valueOf(0.20))
                .setScale(2, RoundingMode.HALF_UP);

        allocation.put("needs", needs);
        allocation.put("wants", wants);
        allocation.put("savings", savings);

        log.info("50-30-20 allocation for income ₹{}: Needs=₹{}, Wants=₹{}, Savings=₹{}",
                income, needs, wants, savings);

        return allocation;
    }

    /**
     * Calculate category allocation percentages
     */
    public Map<String, Double> calculateCategoryAllocations() {
        BigDecimal monthlyIncome = calculateMonthlyIncome();

        if (monthlyIncome.compareTo(BigDecimal.ZERO) == 0) {
            return new HashMap<>();
        }

        // Get last month's spending
        LocalDate startDate = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        LocalDate endDate = LocalDate.now().minusMonths(1).withDayOfMonth(
                LocalDate.now().minusMonths(1).lengthOfMonth());

        ProfileEntity profile = profileServices.getCurrentProfile();
        List<ExpenseEntity> expenses = expenseRepository
                .findByProfileIdAndDateBetween(profile.getId(), startDate, endDate);

        Map<String, BigDecimal> categorySpending = expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null ? e.getCategory().getName() : "Other",
                        Collectors.reducing(BigDecimal.ZERO, ExpenseEntity::getAmount, BigDecimal::add)));

        Map<String, Double> allocations = new HashMap<>();
        for (Map.Entry<String, BigDecimal> entry : categorySpending.entrySet()) {
            double percentage = entry.getValue()
                    .divide(monthlyIncome, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
            allocations.put(entry.getKey(), percentage);
        }

        return allocations;
    }

    /**
     * Detect overspending categories
     */
    public List<String> detectOverspendingCategories() {
        Map<String, BigDecimal> suggested = suggestCategoryBudgets();

        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate today = LocalDate.now();

        ProfileEntity profile = profileServices.getCurrentProfile();
        List<ExpenseEntity> monthExpenses = expenseRepository
                .findByProfileIdAndDateBetween(profile.getId(), startOfMonth, today);

        Map<String, BigDecimal> actualSpending = monthExpenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null ? e.getCategory().getName() : "Other",
                        Collectors.reducing(BigDecimal.ZERO, ExpenseEntity::getAmount, BigDecimal::add)));

        List<String> overspending = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : actualSpending.entrySet()) {
            String category = entry.getKey();
            BigDecimal actual = entry.getValue();
            BigDecimal budget = suggested.getOrDefault(category, BigDecimal.ZERO);

            if (budget.compareTo(BigDecimal.ZERO) > 0 && actual.compareTo(budget) > 0) {
                overspending.add(category);
            }
        }

        return overspending;
    }

    // ==================== HELPER METHODS ====================

    /**
     * Calculate monthly income
     */
    private BigDecimal calculateMonthlyIncome() {
        ProfileEntity profile = profileServices.getCurrentProfile();

        // Get last 3 months income
        LocalDate startDate = LocalDate.now().minusMonths(3);
        LocalDate endDate = LocalDate.now();

        List<IncomeEntity> incomes = incomeRepository
                .findByProfileIdAndDateBetween(profile.getId(), startDate, endDate);

        if (incomes.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalIncome = incomes.stream()
                .map(IncomeEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate average monthly income
        long months = ChronoUnit.MONTHS.between(startDate, endDate) + 1;
        return totalIncome.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
    }

    /**
     * Distribute budget among categories
     */
    private void distributeBudget(List<CategoryEntity> categories, BigDecimal totalBudget,
            Map<String, BigDecimal> categoryBudgets) {
        if (categories.isEmpty())
            return;

        // Equal distribution for now (can be enhanced with historical data)
        BigDecimal perCategory = totalBudget.divide(
                BigDecimal.valueOf(categories.size()), 2, RoundingMode.HALF_UP);

        for (CategoryEntity category : categories) {
            categoryBudgets.put(category.getName(), perCategory);
        }
    }

    /**
     * Calculate average monthly spending per category
     */
    private Map<String, BigDecimal> calculateAverageMonthlySpending(List<ExpenseEntity> expenses) {
        Map<String, BigDecimal> categoryTotals = expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null ? e.getCategory().getName() : "Other",
                        Collectors.reducing(BigDecimal.ZERO, ExpenseEntity::getAmount, BigDecimal::add)));

        // Divide by 3 (3 months of data)
        Map<String, BigDecimal> averages = new HashMap<>();
        for (Map.Entry<String, BigDecimal> entry : categoryTotals.entrySet()) {
            BigDecimal avg = entry.getValue().divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
            averages.put(entry.getKey(), avg);
        }

        return averages;
    }

    /**
     * Generate adjustment reason
     */
    private String generateAdjustmentReason(String category, String adjustmentType, double percentage) {
        if (adjustmentType.equals("REDUCE")) {
            if (percentage > 50) {
                return String.format("Your %s spending is significantly high. Consider cutting back.", category);
            } else if (percentage > 30) {
                return String.format("You're overspending on %s. Small reductions can help.", category);
            } else {
                return String.format("Minor adjustment needed in %s spending.", category);
            }
        } else {
            return String.format("You have room to increase %s budget if needed.", category);
        }
    }

}
