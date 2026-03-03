package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.dto.AIRecommendationDTO;
import com.NirajCS.MoneyManager.dto.AlertDTO;
import com.NirajCS.MoneyManager.dto.CategoryAnalyticsDTO;
import com.NirajCS.MoneyManager.dto.InsightsDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIAssistantService {

    private final AnalyticsService analyticsService;
    private final AIRecommendationService recommendationService;
    private final AlertService alertService;
    private final ExpenseServices expenseServices;
    private final IncomeServices incomeServices;
    private final AIChatService aiChatService;

    /**
     * Get comprehensive financial insights for current user
     */
    public InsightsDTO getFinancialInsights() {
        // Get basic financial data
        BigDecimal totalIncome = incomeServices.getTotalIncomeForCurrentUser();
        BigDecimal totalExpense = expenseServices.getTotalExpenseForCurrentUser();
        BigDecimal totalBalance = totalIncome.subtract(totalExpense);

        // Calculate savings rate
        BigDecimal savingsRate = totalIncome.compareTo(BigDecimal.ZERO) > 0
                ? totalBalance.divide(totalIncome, 4, java.math.RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;

        // Get monthly spending analysis
        Map<String, CategoryAnalyticsDTO> monthlyAnalysis = analyticsService.analyzeMonthlySpending(LocalDate.now());

        // Extract category breakdown
        Map<String, BigDecimal> categoryBreakdown = new HashMap<>();
        List<String> topSpendingCategories = new ArrayList<>();

        monthlyAnalysis.values().stream()
                .sorted((a, b) -> b.getTotalAmount().compareTo(a.getTotalAmount()))
                .forEach(dto -> {
                    categoryBreakdown.put(dto.getCategoryName(), dto.getTotalAmount());
                    if (topSpendingCategories.size() < 5) {
                        topSpendingCategories.add(dto.getCategoryName());
                    }
                });

        // Get insights
        List<String> insights = analyticsService.generateSpendingInsights();

        // Get recommendations
        List<AIRecommendationDTO> recommendations = recommendationService.getActiveRecommendations();

        // Get recent alerts
        List<AlertDTO> recentAlerts = alertService.getUnreadAlerts();

        // Build trends data
        Map<String, Object> trends = new HashMap<>();
        trends.put("savingsRate", savingsRate);

        // Calculate monthly spending trend for last 6 months
        Map<String, Object> spendingTrend = analyticsService.calculateMonthlySpendingTrend(6);
        trends.put("spendingTrend", spendingTrend);
        trends.put("monthOverMonth", spendingTrend.get("trend"));

        return InsightsDTO.builder()
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .totalBalance(totalBalance)
                .savingsRate(savingsRate)
                .categoryBreakdown(categoryBreakdown)
                .topSpendingCategories(topSpendingCategories)
                .insights(insights)
                .recommendations(recommendations)
                .recentAlerts(recentAlerts)
                .trends(trends)
                .build();
    }

    /**
     * Process new transaction and generate real-time insights
     */
    public void processNewTransaction(String transactionType) {
        log.info("Processing new {} transaction for AI analysis", transactionType);

        // Check for alerts
        alertService.checkAndGenerateAlerts();

        // Generate new recommendations if needed
        recommendationService.generateRecommendations();
    }

    /**
     * Get insights for dashboard
     */
    public Map<String, Object> getDashboardInsights() {
        Map<String, Object> dashboardData = new HashMap<>();

        // Get unread alert count
        Long unreadAlerts = alertService.getUnreadAlertCount();
        dashboardData.put("unreadAlerts", unreadAlerts);

        // Get top recommendation
        List<AIRecommendationDTO> recommendations = recommendationService.getActiveRecommendations();
        if (!recommendations.isEmpty()) {
            dashboardData.put("topRecommendation", recommendations.get(0));
        }

        // Get quick insights
        List<String> insights = analyticsService.generateSpendingInsights();
        if (!insights.isEmpty()) {
            dashboardData.put("quickInsight", insights.get(0));
        }

        return dashboardData;
    }

    /**
     * Get category-specific analytics
     */
    public CategoryAnalyticsDTO getCategoryAnalytics(Long categoryId, String period, int months) {
        Map<String, Object> trendData = analyticsService.calculateCategoryTrends(categoryId, months);

        // Get current period data
        Map<String, CategoryAnalyticsDTO> currentAnalysis = analyticsService.analyzeMonthlySpending(LocalDate.now());

        // Find the category in current analysis
        for (CategoryAnalyticsDTO dto : currentAnalysis.values()) {
            if (dto.getCategoryId().equals(categoryId)) {
                dto.setTrend((String) trendData.get("trend"));
                return dto;
            }
        }

        return null;
    }

    /**
     * AI chat interface using the configured LLM provider
     */
    public Map<String, Object> askQuestion(String question) {
        log.info("Processing AI chat question with LLM: {}", question);

        // Get basic financial data for context injection
        BigDecimal totalIncome = incomeServices.getTotalIncomeForCurrentUser();
        BigDecimal totalExpense = expenseServices.getTotalExpenseForCurrentUser();
        BigDecimal totalBalance = totalIncome.subtract(totalExpense);
        BigDecimal savingsRate = totalIncome.compareTo(BigDecimal.ZERO) > 0
                ? totalBalance.divide(totalIncome, 4, java.math.RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;

        // Build personalized financial context
        String context = """
                User financial summary:
                - Total income: %s
                - Total expense: %s
                - Total balance: %s
                - Savings rate: %s%%

                Question: %s
                """.formatted(totalIncome, totalExpense, totalBalance, savingsRate, question);

        // Get response from LLM
        String answer = aiChatService.ask(context);

        // Generate suggestions based on context if empty or generic
        List<String> suggestions = new ArrayList<>();
        if (question.toLowerCase().contains("save") || question.toLowerCase().contains("budget")) {
            suggestions.add("Track daily expenses meticulously");
            suggestions.add("Set a monthly savings goal of 20%");
            suggestions.add("Use the 50/30/20 rule");
        } else {
            suggestions.add("Check your insights dashboard");
            suggestions.add("Review top spending categories");
            suggestions.add("View your next month's predictions");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("answer", answer);
        response.put("suggestions", suggestions);
        response.put("usedContext", true);

        return response;
    }
}
