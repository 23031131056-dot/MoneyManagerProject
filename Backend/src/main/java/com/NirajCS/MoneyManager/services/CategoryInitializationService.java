package com.NirajCS.MoneyManager.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for initializing predefined India-friendly income and expense
 * categories
 * Based on comprehensive real-world categories for Indian users
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryInitializationService {

    private final CategoryRepository categoryRepository;

    /**
     * Initialize all predefined categories for a new user profile
     */
    @Transactional
    public void initializePredefinedCategories(ProfileEntity profile) {
        log.info("Initializing predefined categories for profile: {}", profile.getId());

        List<CategoryEntity> categories = new ArrayList<>();

        // Add all income categories
        categories.addAll(createIncomeCategories(profile));

        // Add all expense categories
        categories.addAll(createExpenseCategories(profile));

        // Save all categories
        categoryRepository.saveAll(categories);

        log.info("Successfully initialized {} predefined categories for profile: {}",
                categories.size(), profile.getId());
    }

    /**
     * Create all predefined income categories
     */
    private List<CategoryEntity> createIncomeCategories(ProfileEntity profile) {
        List<CategoryEntity> incomeCategories = new ArrayList<>();

        // 🔹 Primary Income
        incomeCategories.add(createCategory(profile, "Salary", "💼", "INCOME", "PRIMARY",
                "MONTHLY", false, "Monthly salary from employment"));

        incomeCategories.add(createCategory(profile, "Freelancing", "💻", "INCOME", "PRIMARY",
                "OCCASIONAL", false, "Income from freelance work or part-time projects"));

        incomeCategories.add(createCategory(profile, "Business Income", "🏢", "INCOME", "PRIMARY",
                "MONTHLY", false, "Revenue from business operations"));

        incomeCategories.add(createCategory(profile, "Daily Wage", "👷", "INCOME", "PRIMARY",
                "DAILY", false, "Daily wage or contract work income"));

        // 🔹 Secondary / Irregular Income
        incomeCategories.add(createCategory(profile, "Bonuses", "🎁", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Performance bonuses and incentives"));

        incomeCategories.add(createCategory(profile, "Overtime Pay", "⏰", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Extra pay for overtime work"));

        incomeCategories.add(createCategory(profile, "Commission", "💰", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Sales commission and performance-based income"));

        incomeCategories.add(createCategory(profile, "Tips", "🙏", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Tips and gratuities received"));

        incomeCategories.add(createCategory(profile, "Side Hustles", "🚀", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Income from YouTube, blogging, game dev, etc."));

        incomeCategories.add(createCategory(profile, "Rental Income", "🏠", "INCOME", "SECONDARY",
                "MONTHLY", true, "Income from property rentals"));

        incomeCategories.add(createCategory(profile, "Interest", "🏦", "INCOME", "SECONDARY",
                "MONTHLY", false, "Interest from savings, FD, or investments"));

        incomeCategories.add(createCategory(profile, "Dividends", "📈", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Dividend income from stocks and mutual funds"));

        incomeCategories.add(createCategory(profile, "Cashbacks & Rewards", "🎯", "INCOME", "SECONDARY",
                "OCCASIONAL", false, "Cashbacks, rewards, and loyalty points"));

        // 🔹 Occasional / One-time Income
        incomeCategories.add(createCategory(profile, "Gifts", "🎀", "INCOME", "OCCASIONAL",
                "ONE_TIME", false, "Money received as gifts"));

        incomeCategories.add(createCategory(profile, "Refunds", "↩️", "INCOME", "OCCASIONAL",
                "ONE_TIME", false, "Refunds from purchases or services"));

        incomeCategories.add(createCategory(profile, "Selling Items", "🛒", "INCOME", "OCCASIONAL",
                "ONE_TIME", false, "Income from selling phone, bike, old items, etc."));

        incomeCategories.add(createCategory(profile, "Scholarships", "🎓", "INCOME", "OCCASIONAL",
                "OCCASIONAL", false, "Scholarships and stipends"));

        return incomeCategories;
    }

    /**
     * Create all predefined expense categories
     */
    private List<CategoryEntity> createExpenseCategories(ProfileEntity profile) {
        List<CategoryEntity> expenseCategories = new ArrayList<>();

        // 🏠 Fixed Monthly Expenses
        expenseCategories.add(createCategory(profile, "Rent", "🏠", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Monthly house rent"));

        expenseCategories.add(createCategory(profile, "Home EMI", "🏡", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Home loan EMI payment"));

        expenseCategories.add(createCategory(profile, "Internet", "🌐", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Internet and broadband bills"));

        expenseCategories.add(createCategory(profile, "Mobile Recharge", "📱", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Mobile phone recharge and bills"));

        expenseCategories.add(createCategory(profile, "Electricity", "💡", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Electricity bill"));

        expenseCategories.add(createCategory(profile, "Water Bill", "💧", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Water supply bill"));

        expenseCategories.add(createCategory(profile, "Gas", "🔥", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "LPG cylinder and gas bills"));

        expenseCategories.add(createCategory(profile, "Subscriptions", "📺", "EXPENSE", "FIXED_MONTHLY",
                "MONTHLY", true, "Netflix, Spotify, Amazon Prime, etc."));

        // 🍔 Daily / Variable Expenses
        expenseCategories.add(createCategory(profile, "Groceries", "🛒", "EXPENSE", "DAILY_VARIABLE",
                "WEEKLY", false, "Grocery shopping and household items"));

        expenseCategories.add(createCategory(profile, "Eating Outside", "🍽️", "EXPENSE", "DAILY_VARIABLE",
                "OCCASIONAL", false, "Dining at restaurants and food delivery"));

        expenseCategories.add(createCategory(profile, "Tea & Coffee", "☕", "EXPENSE", "DAILY_VARIABLE",
                "DAILY", false, "Tea, coffee, and beverages"));

        expenseCategories.add(createCategory(profile, "Snacks", "🍿", "EXPENSE", "DAILY_VARIABLE",
                "DAILY", false, "Snacks and quick bites"));

        expenseCategories.add(createCategory(profile, "Fruits & Vegetables", "🥬", "EXPENSE", "DAILY_VARIABLE",
                "WEEKLY", false, "Fresh fruits and vegetables"));

        // 🚕 Travel Expenses
        expenseCategories.add(createCategory(profile, "Public Transport", "🚌", "EXPENSE", "TRAVEL",
                "DAILY", false, "Bus, train, metro, and auto fares"));

        expenseCategories.add(createCategory(profile, "Petrol", "⛽", "EXPENSE", "TRAVEL",
                "WEEKLY", false, "Petrol and diesel for vehicle"));

        expenseCategories.add(createCategory(profile, "Cab", "🚕", "EXPENSE", "TRAVEL",
                "OCCASIONAL", false, "Uber, Ola, and taxi fares"));

        expenseCategories.add(createCategory(profile, "Parking", "🅿️", "EXPENSE", "TRAVEL",
                "OCCASIONAL", false, "Parking fees and tolls"));

        // 🛍 Lifestyle Expenses
        expenseCategories.add(createCategory(profile, "Shopping", "👕", "EXPENSE", "LIFESTYLE",
                "OCCASIONAL", false, "Clothes, shoes, and fashion items"));

        expenseCategories.add(createCategory(profile, "Personal Care", "💇", "EXPENSE", "LIFESTYLE",
                "OCCASIONAL", false, "Salon, grooming, and cosmetics"));

        expenseCategories.add(createCategory(profile, "Entertainment", "🎬", "EXPENSE", "LIFESTYLE",
                "OCCASIONAL", false, "Movies, games, and entertainment"));

        expenseCategories.add(createCategory(profile, "Gadgets", "📱", "EXPENSE", "LIFESTYLE",
                "OCCASIONAL", false, "Electronics and gadgets"));

        // 🏥 Health Expenses
        expenseCategories.add(createCategory(profile, "Doctor Visits", "👨‍⚕️", "EXPENSE", "HEALTH",
                "OCCASIONAL", false, "Doctor consultations and checkups"));

        expenseCategories.add(createCategory(profile, "Medicines", "💊", "EXPENSE", "HEALTH",
                "OCCASIONAL", false, "Medicines and medical supplies"));

        expenseCategories.add(createCategory(profile, "Gym", "💪", "EXPENSE", "HEALTH",
                "MONTHLY", true, "Gym membership and fitness"));

        expenseCategories.add(createCategory(profile, "Health Insurance", "🏥", "EXPENSE", "HEALTH",
                "MONTHLY", true, "Health insurance premium"));

        // 📚 Education / Career Expenses
        expenseCategories.add(createCategory(profile, "Courses", "📖", "EXPENSE", "EDUCATION",
                "OCCASIONAL", false, "Online courses and training"));

        expenseCategories.add(createCategory(profile, "Books", "📚", "EXPENSE", "EDUCATION",
                "OCCASIONAL", false, "Books and study materials"));

        expenseCategories.add(createCategory(profile, "Certifications", "🎓", "EXPENSE", "EDUCATION",
                "OCCASIONAL", false, "Professional certifications and exams"));

        expenseCategories.add(createCategory(profile, "Study Internet", "🌐", "EXPENSE", "EDUCATION",
                "MONTHLY", false, "Internet packs for study and learning"));

        expenseCategories.add(createCategory(profile, "Exam Fees", "📝", "EXPENSE", "EDUCATION",
                "OCCASIONAL", false, "Examination and application fees"));

        // 🧾 Financial Expenses
        expenseCategories.add(createCategory(profile, "Loan EMI", "💳", "EXPENSE", "FINANCIAL",
                "MONTHLY", true, "Personal loan, car loan, or other EMIs"));

        expenseCategories.add(createCategory(profile, "Credit Card Bills", "💳", "EXPENSE", "FINANCIAL",
                "MONTHLY", true, "Credit card payment"));

        expenseCategories.add(createCategory(profile, "Investments", "📊", "EXPENSE", "FINANCIAL",
                "MONTHLY", false, "SIP, mutual funds, and investments"));

        expenseCategories.add(createCategory(profile, "Savings Deposits", "🏦", "EXPENSE", "FINANCIAL",
                "MONTHLY", false, "Fixed deposits and savings"));

        // 🎉 Occasional Expenses
        expenseCategories.add(createCategory(profile, "Travel & Trips", "✈️", "EXPENSE", "OCCASIONAL",
                "OCCASIONAL", false, "Vacation and travel expenses"));

        expenseCategories.add(createCategory(profile, "Festivals", "🎊", "EXPENSE", "OCCASIONAL",
                "OCCASIONAL", false, "Festival celebrations and events"));

        expenseCategories.add(createCategory(profile, "Gifts to Others", "🎁", "EXPENSE", "OCCASIONAL",
                "OCCASIONAL", false, "Gifts for friends and family"));

        expenseCategories.add(createCategory(profile, "Repairs", "🔧", "EXPENSE", "OCCASIONAL",
                "OCCASIONAL", false, "Bike, phone, laptop repairs"));

        expenseCategories.add(createCategory(profile, "Emergency", "🚨", "EXPENSE", "OCCASIONAL",
                "ONE_TIME", false, "Unexpected emergency expenses"));

        return expenseCategories;
    }

    /**
     * Helper method to create a category entity
     */
    private CategoryEntity createCategory(ProfileEntity profile, String name, String icon,
            String type, String subType, String frequency, Boolean isRecurring, String description) {
        return CategoryEntity.builder()
                .profile(profile)
                .name(name)
                .icon(icon)
                .type(type)
                .subType(subType)
                .frequency(frequency)
                .isRecurring(isRecurring)
                .isPredefined(true)
                .description(description)
                .build();
    }

    /**
     * Check if predefined categories already exist for a profile
     */
    public boolean hasPredefinedCategories(Long profileId) {
        return categoryRepository.countByProfileIdAndIsPredefined(profileId, true) > 0;
    }
}
