package com.NirajCS.MoneyManager.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity for tracking seasonal spending patterns (festivals, holidays, etc.)
 */
@Entity
@Table(name = "tbl_seasonal_patterns")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeasonalPatternEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private ProfileEntity profile;

    @Column(nullable = false, length = 50)
    private String seasonType; // FESTIVAL, HOLIDAY, MONTH_END, SALARY_DAY

    @Column(nullable = false, length = 100)
    private String seasonName; // Diwali, Holi, Christmas, etc.

    @Column
    private Integer month; // 1-12

    @Column
    private Integer dayOfMonth; // Optional, for fixed-date events

    @Column(precision = 10, scale = 2)
    private BigDecimal averageSpending;

    @Column(precision = 10, scale = 2)
    private BigDecimal peakSpending;

    @Column
    private Integer occurrenceCount; // How many times this pattern was observed

    @Column(length = 100)
    private String topCategory; // Category with most spending during this season

    @Column(precision = 10, scale = 2)
    private BigDecimal categorySpending;

    @Column
    private LocalDate lastOccurrence;

    @Column
    private LocalDate nextOccurrence;

    @Column(columnDefinition = "TEXT")
    private String insights; // JSON with additional insights

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
