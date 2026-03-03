package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.dto.FestivalBudgetDTO;
import com.NirajCS.MoneyManager.dto.SeasonalPatternDTO;
import com.NirajCS.MoneyManager.entity.ExpenseEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.entity.SeasonalPatternEntity;
import com.NirajCS.MoneyManager.repository.ExpenseRepository;
import com.NirajCS.MoneyManager.repository.SeasonalPatternRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for analyzing seasonal spending patterns and festivals
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeasonalAnalysisService {

    private final SeasonalPatternRepository seasonalPatternRepository;
    private final ExpenseRepository expenseRepository;
    private final ProfileServices profileServices;

    // Indian festival dates (approximate, as some follow lunar calendar)
    private static final Map<String, String> FESTIVAL_MONTHS = Map.ofEntries(
            Map.entry("Diwali", "10-11"), // October-November
            Map.entry("Holi", "03"), // March
            Map.entry("Raksha Bandhan", "08"), // August
            Map.entry("Ganesh Chaturthi", "08-09"), // August-September
            Map.entry("Durga Puja", "09-10"), // September-October
            Map.entry("Navratri", "09-10"), // September-October
            Map.entry("Onam", "08-09"), // August-September
            Map.entry("Pongal", "01"), // January
            Map.entry("Eid", "VARIES"), // Varies (lunar calendar)
            Map.entry("Christmas", "12"), // December
            Map.entry("New Year", "01"), // January
            Map.entry("Independence Day", "08"), // August 15
            Map.entry("Republic Day", "01") // January 26
    );

    /**
     * Analyze spending for a specific festival
     */
    public Map<String, Object> analyzeFestivalSpending(String festivalName) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Analyzing festival spending for: {} and user: {}", festivalName, profile.getId());

        Map<String, Object> analysis = new HashMap<>();

        // Get or create seasonal pattern
        Optional<SeasonalPatternEntity> patternOpt = seasonalPatternRepository
                .findByProfileIdAndSeasonName(profile.getId(), festivalName);

        if (patternOpt.isEmpty()) {
            // First time analyzing this festival
            analysis.put("status", "NO_DATA");
            analysis.put("message", "No historical data for " + festivalName);
            return analysis;
        }

        SeasonalPatternEntity pattern = patternOpt.get();

        analysis.put("festivalName", festivalName);
        analysis.put("averageSpending", pattern.getAverageSpending());
        analysis.put("peakSpending", pattern.getPeakSpending());
        analysis.put("occurrenceCount", pattern.getOccurrenceCount());
        analysis.put("topCategory", pattern.getTopCategory());
        analysis.put("lastOccurrence", pattern.getLastOccurrence());
        analysis.put("nextOccurrence", pattern.getNextOccurrence());

        // Calculate trend
        String trend = calculateSpendingTrend(pattern);
        analysis.put("trend", trend);

        return analysis;
    }

    /**
     * Detect all seasonal patterns for the user
     */
    public List<SeasonalPatternDTO> detectSeasonalPatterns() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Detecting seasonal patterns for user: {}", profile.getId());

        // Analyze historical data and detect patterns
        analyzeAndUpdatePatterns();

        // Get all patterns
        List<SeasonalPatternEntity> patterns = seasonalPatternRepository.findByProfileId(profile.getId());

        return patterns.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Predict expenses for a specific festival
     */
    public BigDecimal predictFestivalExpenses(String festivalName) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Predicting festival expenses for: {}", festivalName);

        Optional<SeasonalPatternEntity> patternOpt = seasonalPatternRepository
                .findByProfileIdAndSeasonName(profile.getId(), festivalName);

        if (patternOpt.isEmpty()) {
            log.warn("No historical data for festival: {}", festivalName);
            return BigDecimal.ZERO;
        }

        SeasonalPatternEntity pattern = patternOpt.get();

        // Use average spending with 10% buffer for inflation
        BigDecimal prediction = pattern.getAverageSpending()
                .multiply(BigDecimal.valueOf(1.10))
                .setScale(2, RoundingMode.HALF_UP);

        log.info("Predicted spending for {}: ₹{}", festivalName, prediction);
        return prediction;
    }

    /**
     * Get upcoming festivals with budget recommendations
     */
    public List<FestivalBudgetDTO> getUpcomingFestivalBudgets() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        LocalDate today = LocalDate.now();
        LocalDate futureDate = today.plusDays(90); // Next 3 months

        log.info("Getting upcoming festival budgets for user: {}", profile.getId());

        List<SeasonalPatternEntity> upcomingPatterns = seasonalPatternRepository
                .findUpcomingPatterns(profile.getId(), today, futureDate);

        return upcomingPatterns.stream()
                .map(this::convertToFestivalBudgetDTO)
                .sorted(Comparator.comparing(FestivalBudgetDTO::getDaysUntil))
                .collect(Collectors.toList());
    }

    /**
     * Analyze month-end spending patterns
     */
    public Map<String, Object> analyzeMonthEndPatterns() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Analyzing month-end patterns for user: {}", profile.getId());

        Map<String, Object> analysis = new HashMap<>();

        // Get expenses from last 6 months
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(6);

        List<ExpenseEntity> expenses = expenseRepository
                .findByProfileIdAndDateBetween(profile.getId(), startDate, endDate);

        // Group by month-end period (last 5 days of month)
        Map<String, BigDecimal> monthEndSpending = new HashMap<>();
        BigDecimal totalMonthEndSpending = BigDecimal.ZERO;
        int monthEndDays = 0;

        for (ExpenseEntity expense : expenses) {
            int dayOfMonth = expense.getDate().getDayOfMonth();
            int lastDay = expense.getDate().lengthOfMonth();

            // Consider last 5 days as month-end
            if (dayOfMonth >= lastDay - 4) {
                String monthKey = expense.getDate().getYear() + "-" + expense.getDate().getMonthValue();
                monthEndSpending.merge(monthKey, expense.getAmount(), BigDecimal::add);
                totalMonthEndSpending = totalMonthEndSpending.add(expense.getAmount());
                monthEndDays++;
            }
        }

        BigDecimal avgMonthEndSpending = monthEndDays > 0
                ? totalMonthEndSpending.divide(BigDecimal.valueOf(monthEndDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        analysis.put("averageMonthEndSpending", avgMonthEndSpending);
        analysis.put("totalMonthEndSpending", totalMonthEndSpending);
        analysis.put("monthEndDaysAnalyzed", monthEndDays);
        analysis.put("pattern", monthEndSpending);

        return analysis;
    }

    /**
     * Analyze and update seasonal patterns based on historical data
     */
    public void analyzeAndUpdatePatterns() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Analyzing and updating seasonal patterns for user: {}", profile.getId());

        // Analyze each major festival
        for (String festivalName : FESTIVAL_MONTHS.keySet()) {
            analyzeFestivalPattern(festivalName);
        }
    }

    /**
     * Analyze pattern for a specific festival
     */
    private void analyzeFestivalPattern(String festivalName) {
        ProfileEntity profile = profileServices.getCurrentProfile();

        // Get historical expenses around festival dates
        List<BigDecimal> festivalSpendings = new ArrayList<>();
        Map<String, BigDecimal> categorySpending = new HashMap<>();

        // Analyze last 3 years
        for (int year = LocalDate.now().getYear() - 3; year <= LocalDate.now().getYear(); year++) {
            LocalDate festivalDate = getFestivalDate(festivalName, year);
            if (festivalDate == null)
                continue;

            // Get expenses 7 days before and after festival
            LocalDate startDate = festivalDate.minusDays(7);
            LocalDate endDate = festivalDate.plusDays(7);

            List<ExpenseEntity> expenses = expenseRepository
                    .findByProfileIdAndDateBetween(profile.getId(), startDate, endDate);

            BigDecimal totalSpending = expenses.stream()
                    .map(ExpenseEntity::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (totalSpending.compareTo(BigDecimal.ZERO) > 0) {
                festivalSpendings.add(totalSpending);

                // Track category spending
                for (ExpenseEntity expense : expenses) {
                    String category = expense.getCategory() != null
                            ? expense.getCategory().getName()
                            : "Other";
                    categorySpending.merge(category, expense.getAmount(), BigDecimal::add);
                }
            }
        }

        if (festivalSpendings.isEmpty()) {
            log.debug("No spending data found for festival: {}", festivalName);
            return;
        }

        // Calculate statistics
        BigDecimal avgSpending = festivalSpendings.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(festivalSpendings.size()), 2, RoundingMode.HALF_UP);

        BigDecimal peakSpending = festivalSpendings.stream()
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        // Find top category
        String topCategory = categorySpending.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Shopping");

        BigDecimal topCategorySpending = categorySpending.getOrDefault(topCategory, BigDecimal.ZERO);

        // Get or create pattern
        SeasonalPatternEntity pattern = seasonalPatternRepository
                .findByProfileIdAndSeasonName(profile.getId(), festivalName)
                .orElse(SeasonalPatternEntity.builder()
                        .profile(profile)
                        .seasonName(festivalName)
                        .seasonType("FESTIVAL")
                        .build());

        // Update pattern
        pattern.setAverageSpending(avgSpending);
        pattern.setPeakSpending(peakSpending);
        pattern.setOccurrenceCount(festivalSpendings.size());
        pattern.setTopCategory(topCategory);
        pattern.setCategorySpending(topCategorySpending);
        pattern.setLastOccurrence(getFestivalDate(festivalName, LocalDate.now().getYear() - 1));
        pattern.setNextOccurrence(getFestivalDate(festivalName, LocalDate.now().getYear()));

        // Set month
        String monthStr = FESTIVAL_MONTHS.get(festivalName);
        if (monthStr != null && !monthStr.equals("VARIES") && !monthStr.contains("-")) {
            pattern.setMonth(Integer.parseInt(monthStr));
        }

        seasonalPatternRepository.save(pattern);
        log.info("Updated seasonal pattern for: {}", festivalName);
    }

    /**
     * Get approximate festival date
     */
    private LocalDate getFestivalDate(String festivalName, int year) {
        // Fixed-date festivals
        switch (festivalName) {
            case "Christmas":
                return LocalDate.of(year, 12, 25);
            case "New Year":
                return LocalDate.of(year, 1, 1);
            case "Independence Day":
                return LocalDate.of(year, 8, 15);
            case "Republic Day":
                return LocalDate.of(year, 1, 26);
            case "Pongal":
                return LocalDate.of(year, 1, 14);
            // Approximate dates for lunar calendar festivals
            case "Diwali":
                return LocalDate.of(year, 10, 24); // Approximate
            case "Holi":
                return LocalDate.of(year, 3, 8); // Approximate
            case "Raksha Bandhan":
                return LocalDate.of(year, 8, 15); // Approximate
            case "Ganesh Chaturthi":
                return LocalDate.of(year, 9, 1); // Approximate
            case "Durga Puja":
                return LocalDate.of(year, 10, 10); // Approximate
            case "Navratri":
                return LocalDate.of(year, 10, 3); // Approximate
            case "Onam":
                return LocalDate.of(year, 8, 28); // Approximate
            default:
                return null;
        }
    }

    /**
     * Calculate spending trend
     */
    private String calculateSpendingTrend(SeasonalPatternEntity pattern) {
        // Simple trend based on occurrence count
        if (pattern.getOccurrenceCount() < 2) {
            return "STABLE";
        }

        // Compare peak vs average
        if (pattern.getPeakSpending() != null && pattern.getAverageSpending() != null) {
            BigDecimal ratio = pattern.getPeakSpending()
                    .divide(pattern.getAverageSpending(), 2, RoundingMode.HALF_UP);

            if (ratio.compareTo(BigDecimal.valueOf(1.2)) > 0) {
                return "INCREASING";
            } else if (ratio.compareTo(BigDecimal.valueOf(0.8)) < 0) {
                return "DECREASING";
            }
        }

        return "STABLE";
    }

    /**
     * Convert entity to DTO
     */
    private SeasonalPatternDTO convertToDTO(SeasonalPatternEntity pattern) {
        LocalDate nextOccurrence = pattern.getNextOccurrence();
        Integer daysUntil = nextOccurrence != null
                ? (int) ChronoUnit.DAYS.between(LocalDate.now(), nextOccurrence)
                : null;

        return SeasonalPatternDTO.builder()
                .seasonName(pattern.getSeasonName())
                .seasonType(pattern.getSeasonType())
                .nextOccurrence(nextOccurrence)
                .daysUntil(daysUntil)
                .predictedSpending(predictFestivalExpenses(pattern.getSeasonName()))
                .averageHistoricalSpending(pattern.getAverageSpending())
                .peakSpending(pattern.getPeakSpending())
                .topCategory(pattern.getTopCategory())
                .categorySpending(pattern.getCategorySpending())
                .occurrenceCount(pattern.getOccurrenceCount())
                .trend(calculateSpendingTrend(pattern))
                .build();
    }

    /**
     * Convert to festival budget DTO
     */
    private FestivalBudgetDTO convertToFestivalBudgetDTO(SeasonalPatternEntity pattern) {
        LocalDate nextOccurrence = pattern.getNextOccurrence();
        int daysUntil = nextOccurrence != null
                ? (int) ChronoUnit.DAYS.between(LocalDate.now(), nextOccurrence)
                : 0;

        BigDecimal suggestedBudget = pattern.getAverageSpending()
                .multiply(BigDecimal.valueOf(1.10))
                .setScale(2, RoundingMode.HALF_UP);

        String advice = generatePreparationAdvice(pattern.getSeasonName(), daysUntil);

        return FestivalBudgetDTO.builder()
                .festivalName(pattern.getSeasonName())
                .date(nextOccurrence)
                .daysUntil(daysUntil)
                .suggestedBudget(suggestedBudget)
                .lastYearSpending(pattern.getAverageSpending())
                .averageSpending(pattern.getAverageSpending())
                .preparationAdvice(advice)
                .topCategories(List.of(pattern.getTopCategory()))
                .spendingTrend(calculateSpendingTrend(pattern))
                .build();
    }

    /**
     * Get seasonal insights for upcoming festivals
     */
    public List<String> getSeasonalInsights() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Generating seasonal insights for user: {}", profile.getId());

        List<String> insights = new ArrayList<>();

        // Get all seasonal patterns for the user
        List<SeasonalPatternEntity> patterns = seasonalPatternRepository.findByProfileId(profile.getId());

        if (patterns.isEmpty()) {
            insights.add("Add more transactions to discover festival spending patterns.");
            return insights;
        }

        // Sort by next occurrence
        patterns.sort((p1, p2) -> {
            if (p1.getNextOccurrence() == null)
                return 1;
            if (p2.getNextOccurrence() == null)
                return -1;
            return p1.getNextOccurrence().compareTo(p2.getNextOccurrence());
        });

        // Find the closest festival
        SeasonalPatternEntity closestFestival = patterns.stream()
                .filter(p -> p.getNextOccurrence() != null
                        && p.getNextOccurrence().isAfter(LocalDate.now()))
                .findFirst()
                .orElse(null);

        // Find highest spending festival
        SeasonalPatternEntity highestSpending = patterns.stream()
                .max((p1, p2) -> {
                    BigDecimal avg1 = p1.getAverageSpending() != null ? p1.getAverageSpending() : BigDecimal.ZERO;
                    BigDecimal avg2 = p2.getAverageSpending() != null ? p2.getAverageSpending() : BigDecimal.ZERO;
                    return avg1.compareTo(avg2);
                })
                .orElse(null);

        // Find festivals with increasing trend
        List<SeasonalPatternEntity> increasingFestivals = patterns.stream()
                .filter(p -> "INCREASING".equals(calculateSpendingTrend(p)))
                .collect(Collectors.toList());

        // Generate insights
        if (closestFestival != null && closestFestival.getNextOccurrence() != null) {
            int daysUntil = (int) ChronoUnit.DAYS.between(LocalDate.now(), closestFestival.getNextOccurrence());
            BigDecimal predicted = closestFestival.getAverageSpending() != null
                    ? closestFestival.getAverageSpending().multiply(BigDecimal.valueOf(1.10))
                    : BigDecimal.ZERO;
            insights.add("🎉 " + closestFestival.getSeasonName() + " is coming in " + daysUntil
                    + " days! Budget ₹" + predicted + " for a comfortable experience.");
        }

        if (highestSpending != null && highestSpending.getAverageSpending() != null) {
            insights.add("💰 " + highestSpending.getSeasonName() + " is your biggest spending festival with an average of ₹"
                    + highestSpending.getAverageSpending() + ". Plan accordingly!");
        }

        if (!increasingFestivals.isEmpty()) {
            String festivalNames = increasingFestivals.stream()
                    .map(SeasonalPatternEntity::getSeasonName)
                    .limit(3)
                    .collect(Collectors.joining(", "));
            insights.add("📈 Warning: Spending has been increasing on " + festivalNames + ". Try to control costs this year!");
        }

        // Add category insight
        SeasonalPatternEntity maxCategorySpending = patterns.stream()
                .filter(p -> p.getCategorySpending() != null && p.getCategorySpending().compareTo(BigDecimal.ZERO) > 0)
                .max((p1, p2) -> p1.getCategorySpending().compareTo(p2.getCategorySpending()))
                .orElse(null);

        if (maxCategorySpending != null && maxCategorySpending.getTopCategory() != null) {
            insights.add("🛍️ " + maxCategorySpending.getTopCategory() + " is your top spending category during festivals. Look for deals in this category!");
        }

        // Add general advice
        BigDecimal totalSeasonalBudget = patterns.stream()
                .map(p -> p.getAverageSpending() != null ? p.getAverageSpending() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BigDecimal.valueOf(1.10));

        if (totalSeasonalBudget.compareTo(BigDecimal.ZERO) > 0) {
            insights.add("💡 Total seasonal budget needed for all upcoming festivals: ₹" + totalSeasonalBudget
                    + ". Start saving now to be financially prepared!");
        }

        // Add savings opportunity
        if (patterns.size() >= 2) {
            insights.add("✨ Set a monthly savings goal of ₹" + totalSeasonalBudget.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP)
                    + " to comfortably handle all seasonal expenses without stress.");
        }

        log.info("Generated {} seasonal insights", insights.size());
        return insights;
    }

    /**
     * Get seasonal predictions for all festivals
     */
    public List<Map<String, Object>> getSeasonalPredictions() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        log.info("Getting seasonal predictions for user: {}", profile.getId());

        List<Map<String, Object>> predictions = new ArrayList<>();

        // Get all seasonal patterns for the user
        List<SeasonalPatternEntity> patterns = seasonalPatternRepository.findByProfileId(profile.getId());

        for (SeasonalPatternEntity pattern : patterns) {
            if (pattern.getNextOccurrence() != null) {
                Map<String, Object> prediction = new HashMap<>();

                int daysUntil = (int) ChronoUnit.DAYS.between(LocalDate.now(), pattern.getNextOccurrence());

                // Only include upcoming festivals (next 365 days)
                if (daysUntil > 0 && daysUntil <= 365) {
                    BigDecimal predictedAmount = pattern.getAverageSpending()
                            .multiply(BigDecimal.valueOf(1.10))
                            .setScale(2, RoundingMode.HALF_UP);

                    prediction.put("festivalName", pattern.getSeasonName());
                    prediction.put("date", pattern.getNextOccurrence());
                    prediction.put("daysUntil", daysUntil);
                    prediction.put("predictedAmount", predictedAmount);
                    prediction.put("averageHistorical", pattern.getAverageSpending());
                    prediction.put("peakAmount", pattern.getPeakSpending());
                    prediction.put("topCategory", pattern.getTopCategory());
                    prediction.put("categoryAmount", pattern.getCategorySpending());
                    prediction.put("occurrenceCount", pattern.getOccurrenceCount());
                    prediction.put("trend", calculateSpendingTrend(pattern));
                    prediction.put("confidence", calculateConfidence(pattern.getOccurrenceCount()));

                    // Generate insight message
                    String insight = generatePredictionInsight(pattern, predictedAmount, daysUntil);
                    prediction.put("insight", insight);

                    predictions.add(prediction);
                }
            }
        }

        // Sort by daysUntil (closest festival first)
        predictions.sort((p1, p2) -> ((Integer) p1.get("daysUntil")).compareTo((Integer) p2.get("daysUntil")));

        log.info("Generated {} seasonal predictions", predictions.size());
        return predictions;
    }

    /**
     * Generate prediction insight message
     */
    private String generatePredictionInsight(SeasonalPatternEntity pattern, BigDecimal predictedAmount, int daysUntil) {
        String festival = pattern.getSeasonName();
        String trend = calculateSpendingTrend(pattern);
        String topCategory = pattern.getTopCategory() != null ? pattern.getTopCategory() : "Shopping";

        if (daysUntil > 60) {
            if ("INCREASING".equals(trend)) {
                return "Spending on " + festival + " has been increasing. Budget ₹" + predictedAmount + " this year.";
            } else if ("DECREASING".equals(trend)) {
                return "Good news! Spending on " + festival + " has been decreasing. Expected: ₹" + predictedAmount;
            } else {
                return "Based on past years, expect to spend ₹" + predictedAmount + " on " + festival + ".";
            }
        } else if (daysUntil > 30) {
            return "Start planning for " + festival + " now! Predicted spending: ₹" + predictedAmount + " (mainly on " + topCategory + ")";
        } else if (daysUntil > 14) {
            return festival + " is in " + daysUntil + " days. Plan budget of ₹" + predictedAmount + " to be safe.";
        } else {
            return festival + " is coming soon in " + daysUntil + " days. Finalize your ₹" + predictedAmount + " budget.";
        }
    }

    /**
     * Calculate confidence score based on number of occurrences
     */
    private Integer calculateConfidence(Integer occurrenceCount) {
        if (occurrenceCount == null || occurrenceCount == 0) {
            return 50; // Low confidence with no data
        } else if (occurrenceCount == 1) {
            return 60; // One occurrence
        } else if (occurrenceCount == 2) {
            return 75; // Two occurrences
        } else {
            return 85; // Three or more occurrences
        }
    }

    /**
     * Generate preparation advice
     */
    private String generatePreparationAdvice(String festivalName, int daysUntil) {
        if (daysUntil > 30) {
            return "Start saving early for " + festivalName + ". You have " + daysUntil + " days to prepare.";
        } else if (daysUntil > 14) {
            return festivalName + " is approaching in " + daysUntil + " days. Plan your budget now.";
        } else if (daysUntil > 7) {
            return festivalName + " is next week! Finalize your shopping list and budget.";
        } else {
            return festivalName + " is in " + daysUntil + " days! Last-minute preparations needed.";
        }
    }
}
