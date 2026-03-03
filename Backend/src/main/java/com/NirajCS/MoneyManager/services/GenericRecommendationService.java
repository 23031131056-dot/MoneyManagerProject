package com.NirajCS.MoneyManager.services;

import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Generic recommendations for users with limited data
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GenericRecommendationService {

    /**
     * Get generic recommendations for new users
     */
    public List<Recommendation> getGenericRecommendations() {
        log.info("Generating generic recommendations for new user");
        return Arrays.asList(
                new Recommendation("Set Daily Budget",
                        "Experts recommend a daily budget of ₹2000-3000. Adjust based on your needs.",
                        1),
                new Recommendation("Track All Expenses",
                        "Record every expense, even small ones. Small costs add up quickly.",
                        1),
                new Recommendation("Use Categories",
                        "Organize spending into: Food (35%), Transport (15%), Shopping (20%), Other (30%)",
                        2),
                new Recommendation("50-30-20 Rule",
                        "Allocate: 50% Needs, 30% Wants, 20% Savings. Start tracking to measure.",
                        2),
                new Recommendation("No Impulse Purchases",
                        "Wait 24 hours before buying non-essentials. Most impulse urges fade.",
                        3),
                new Recommendation("Build Emergency Fund",
                        "Save 3-6 months of expenses. Start with ₹10,000-20,000.",
                        3),
                new Recommendation("Review Weekly",
                        "Spend 10 minutes weekly reviewing your spending. Build awareness.",
                        2),
                new Recommendation("Automate Savings",
                        "Set up automatic transfers to savings on payday. Out of sight, out of mind.",
                        4),
                new Recommendation("Reduce Subscriptions",
                        "Cancel unused subscriptions (apps, streaming, gym). Save ₹500-1000/month.",
                        2),
                new Recommendation("Meal Planning",
                        "Plan meals weekly. Reduces food waste and impulse food purchases.",
                        3),
                new Recommendation("Use Cash for Discretionary",
                        "Use cash for fun money. It feels real, helps you spend less.",
                        2),
                new Recommendation("Track Income Too",
                        "Don't just track expenses. Record all income sources for complete picture.",
                        1)
        );
    }

    /**
     * Get recommendations for users with 1-7 days of data
     */
    public List<Recommendation> getInitialRecommendations() {
        log.info("Generating initial recommendations for 1-7 day user");
        return Arrays.asList(
                new Recommendation("Continue Daily Logging",
                        "Keep recording expenses daily. 1 week down, 3 more to go!",
                        1),
                new Recommendation("Identify Your Categories",
                        "Notice which categories you're spending most on. Your food budget?",
                        1),
                new Recommendation("Review This Week",
                        "How much did you spend this week? Compare to your budget.",
                        2),
                new Recommendation("Check Subscriptions",
                        "List all subscriptions and recurring charges. Any you forgot about?",
                        2),
                new Recommendation("Plan Next Week",
                        "Based on this week, plan your budget for next week.",
                        3)
        );
    }

    /**
     * Get recommendations for users with 8-14 days of data
     */
    public List<Recommendation> getEmergingRecommendations() {
        log.info("Generating emerging recommendations for 8-14 day user");
        return Arrays.asList(
                new Recommendation("Check Spending Trends",
                        "Any patterns emerging in your spending? Daily averages becoming clear?",
                        1),
                new Recommendation("Optimize Top 3 Categories",
                        "Focus on your 3 biggest spending categories. Even 10% reduction = savings.",
                        1),
                new Recommendation("Spot Unusual Expenses",
                        "Any unexpected charges this week? Duplicate subscriptions?",
                        2),
                new Recommendation("Plan for Fluctuations",
                        "Some days you spend more. Is it weekends? Social events?",
                        2),
                new Recommendation("Set Weekly Budget",
                        "Create a weekly budget based on your pattern. Aim for consistency.",
                        3)
        );
    }

    /**
     * Get recommendations for users with 15-29 days of data
     */
    public List<Recommendation> getDevelopmentRecommendations() {
        log.info("Generating development recommendations for 15-29 day user");
        return Arrays.asList(
                new Recommendation("Analyze Spending Pattern",
                        "Your spending pattern is becoming clear. What's your average daily spend?",
                        1),
                new Recommendation("Monthly Budget Setting",
                        "Based on 3+ weeks, set realistic monthly budgets for each category.",
                        1),
                new Recommendation("Find Saving Opportunities",
                        "Which categories could be reduced by 15-20%? Start with one.",
                        2),
                new Recommendation("Emergency Fund Target",
                        "Calculate 3 months of expenses. Set realistic monthly savings goal.",
                        2),
                new Recommendation("Almost At ML Predictions",
                        "Just 1 more week until AI can predict your spending! Stay consistent.",
                        3),
                new Recommendation("Build Budget Discipline",
                        "You're 3 weeks in! Strong spending awareness now = habits for life.",
                        3)
        );
    }

    /**
     * Recommendation DTO
     */
    public static class Recommendation {
        private String title;
        private String description;
        private int priority;

        public Recommendation(String title, String description, int priority) {
            this.title = title;
            this.description = description;
            this.priority = priority;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public int getPriority() {
            return priority;
        }

        @Override
        public String toString() {
            return "Recommendation{" +
                    "title='" + title + '\'' +
                    ", description='" + description + '\'' +
                    ", priority=" + priority +
                    '}';
        }
    }
}
