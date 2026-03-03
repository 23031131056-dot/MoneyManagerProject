package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import io.micrometer.common.lang.NonNull;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity to track user behavioral patterns for ML training
 * Captures daily spending behaviors and patterns
 */
@Entity
@Table(name = "tbl_user_behavior_tracking")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBehaviorTrackingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    private LocalDate trackingDate;

    // Daily metrics
    @NonNull
    private BigDecimal dailyExpense; // Total expense for the day

    @NonNull
    private Integer transactionCount; // Number of transactions in the day

    private BigDecimal averageTransactionAmount; // Average amount per transaction

    private Integer dayOfWeek; // 1=Monday, 7=Sunday

    @NonNull
    @Column(length = 50)
    private String dayType; // WEEKDAY, WEEKEND, HOLIDAY

    // Category distribution
    @Column(columnDefinition = "TEXT")
    private String categoryDistribution; // JSON: {"Food": 500, "Transport": 200, ...}

    // Behavioral patterns
    @Column(length = 50)
    private String spendingPattern; // HIGH_SPENDING, NORMAL, LOW_SPENDING, IMPULSE

    private Boolean isAnomalousDay; // Detected as unusual spending pattern

    // Context information
    @Column(length = 100)
    private String weather; // Possible weather influence (if available)

    @Column(length = 255)
    private String notes; // Free text notes about the day

    // ML model input features
    private Integer daysSinceLastTransaction; // Days since previous transaction
    private BigDecimal rollingAverageLast7Days; // 7-day rolling average
    private BigDecimal rollingAverageLast30Days; // 30-day rolling average
    private BigDecimal weeklyTrend; // Week-over-week comparison
    private BigDecimal monthlyTrend; // Month-over-month comparison

    // Behavioral indicators
    @Column(length = 50)
    private String timeOfHighestSpending; // MORNING, AFTERNOON, EVENING, NIGHT

    @NonNull
    private Integer urgencyLevel; // 1-5 scale: 1=planned, 5=impulse/emergency

    private Boolean isFollowingBudget; // Whether user is within budget

    private BigDecimal budgetDeviation; // Actual vs budgeted amount

    // User context
    @Column(length = 50)
    private String userMood; // Optional: user's mood/state

    @Column(length = 255)
    private String externalFactors; // External factors affecting spending (e.g., sales, events)

    // ========== INCOME TRACKING METRICS ==========
    private BigDecimal dailyIncome; // Total income for the day
    private Integer incomeCount; // Number of income transactions
    private Boolean primaryIncomeReceived; // Whether primary income (salary) was received

    @Column(columnDefinition = "TEXT")
    private String incomeSourceDistribution; // JSON: {"PRIMARY": 50000, "SECONDARY": 5000, ...}

    // ========== CATEGORY-SPECIFIC METRICS ==========
    @Column(length = 100)
    private String topSpendingCategory; // Category with highest spending

    private BigDecimal foodExpenseAmount; // Daily food expenses
    private BigDecimal travelExpenseAmount; // Daily travel expenses
    private BigDecimal fixedExpenseAmount; // Fixed monthly expenses paid today

    @Column(columnDefinition = "TEXT")
    private String categoryWiseSpending; // JSON: {"Food": 500, "Transport": 200, ...}

    // ========== PAYMENT METHOD ANALYSIS ==========
    private BigDecimal cashSpending; // Cash transactions total
    private BigDecimal digitalSpending; // Digital payment transactions total
    private BigDecimal creditCardSpending; // Credit card usage

    @Column(columnDefinition = "TEXT")
    private String paymentMethodDistribution; // JSON: {"CASH": 500, "UPI": 1500, ...}

    // ========== RECURRING TRANSACTION TRACKING ==========
    private Integer recurringExpensesPaid; // Count of recurring expenses paid
    private BigDecimal recurringExpensesAmount; // Total recurring expenses
    private Integer missedRecurringPayments; // Count of missed recurring payments

    // ========== ADVANCED FINANCIAL RATIOS ==========
    private BigDecimal incomeToExpenseRatio; // Daily income vs expense
    private BigDecimal fixedToVariableRatio; // Fixed vs variable expense ratio
    private BigDecimal savingsRate; // (Income - Expense) / Income
    private BigDecimal discretionarySpendingRatio; // Non-essential spending percentage

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
