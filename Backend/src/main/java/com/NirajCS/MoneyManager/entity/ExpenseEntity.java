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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
@Table(name = "tbl_expenses")

public class ExpenseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;
    @NonNull
    private String name;
    private String icon;
    @NonNull
    private LocalDate date;
    @NonNull
    private BigDecimal amount;

    // Expense classification and tracking for ML analysis
    @Column(length = 50)
    private String expenseType; // FIXED_MONTHLY, DAILY_VARIABLE, OCCASIONAL

    @Column(length = 50)
    private String paymentMethod; // CASH, DEBIT_CARD, CREDIT_CARD, UPI, NET_BANKING, WALLET

    @Column(length = 200)
    private String merchant; // Merchant/vendor name

    @Column(length = 200)
    private String location; // Where expense occurred

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isRecurring; // Rent, EMI, subscriptions

    @Column(length = 30)
    private String frequency; // MONTHLY, WEEKLY, DAILY, ONE_TIME

    private LocalDate nextDueDate; // For recurring expense reminders

    @Column(columnDefinition = "TEXT")
    private String tags; // Comma-separated tags for additional classification

    @Column(length = 500)
    private String description; // Additional notes

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime UpdatedAt;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    @NonNull
    private CategoryEntity category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @PrePersist
    public void prePersist() {
        if (this.date == null) {
            this.date = LocalDate.now();

        }
    }

}
