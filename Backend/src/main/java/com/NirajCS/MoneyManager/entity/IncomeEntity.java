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
@Table(name = "tbl_incomes")

public class IncomeEntity {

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

    // Income source tracking for ML analysis
    @Column(length = 100)
    private String source; // Income source (e.g., "Acme Corp", "Freelance Client")

    @Column(length = 50)
    private String sourceType; // PRIMARY, SECONDARY, OCCASIONAL

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isRecurring; // Monthly salary, weekly payments, etc.

    @Column(length = 30)
    private String frequency; // MONTHLY, WEEKLY, DAILY, ONE_TIME

    private LocalDate nextExpectedDate; // For recurring income prediction

    @Column(length = 500)
    private String description; // Additional notes

    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime UpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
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
