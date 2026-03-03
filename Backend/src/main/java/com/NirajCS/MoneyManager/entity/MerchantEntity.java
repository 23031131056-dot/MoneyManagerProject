package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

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
 * Entity to track merchant information and spending patterns
 */
@Entity
@Table(name = "tbl_merchants")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MerchantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private ProfileEntity profile;

    @Column(name = "merchant_name", length = 200, nullable = false)
    private String merchantName;

    @Column(name = "normalized_name", length = 200, nullable = false)
    private String normalizedName; // Lowercase, trimmed for matching

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_category_id")
    private CategoryEntity defaultCategory;

    @Column(name = "total_transactions")
    @Builder.Default
    private Integer totalTransactions = 0;

    @Column(name = "total_spent", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal totalSpent = BigDecimal.ZERO;

    @Column(name = "average_amount", precision = 10, scale = 2)
    private BigDecimal averageAmount;

    @Column(name = "last_transaction_date")
    private LocalDate lastTransactionDate;

    @Column(name = "merchant_type", length = 50)
    private String merchantType; // GROCERY, RESTAURANT, FUEL, SHOPPING, etc.

    @Column(length = 200)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String metadata; // JSON for additional data

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
