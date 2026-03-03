package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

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

@Entity
@Table(name = "tbl_alerts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    @Column(length = 50)
    private String alertType; // OVERSPENDING, UNUSUAL_PATTERN, BUDGET_WARNING, SAVINGS_OPPORTUNITY

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = true)
    private CategoryEntity category;

    @NonNull
    @Column(length = 200)
    private String title;

    @NonNull
    @Column(length = 1000)
    private String message;

    @NonNull
    @Column(length = 20)
    private String severity; // LOW, MEDIUM, HIGH

    @NonNull
    @Builder.Default
    private Boolean isRead = false;

    @Column(columnDefinition = "TEXT")
    private String metadata; // JSON string for additional data

    // Anomaly detection fields
    @Column(length = 50)
    private String anomalyType; // SPENDING_SPIKE, UNUSUAL_MERCHANT, FREQUENCY_CHANGE, CATEGORY_ANOMALY

    @Column(precision = 10, scale = 2)
    private BigDecimal expectedAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal actualAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal variance; // Percentage difference

    @Column
    private Double standardDeviations; // How many σ from mean

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
