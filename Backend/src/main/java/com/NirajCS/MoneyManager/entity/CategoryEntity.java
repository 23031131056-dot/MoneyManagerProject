package com.NirajCS.MoneyManager.entity;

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

@Entity
@Table(name = "tbl_categories")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class CategoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;
    @NonNull
    private String name;
    @Column(updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
    private String icon;
    private String type;

    // Metadata for predefined categories
    @Column(length = 50)
    private String subType; // PRIMARY, SECONDARY, OCCASIONAL, FIXED_MONTHLY, DAILY_VARIABLE, TRAVEL,
                            // LIFESTYLE, HEALTH, EDUCATION, FINANCIAL

    @Column(length = 30)
    private String frequency; // DAILY, WEEKLY, MONTHLY, OCCASIONAL, ONE_TIME

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isRecurring; // For rent, EMI, subscriptions

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isPredefined; // System-created vs user-created

    @Column(length = 500)
    private String description; // Category description for user guidance

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    @NonNull
    private ProfileEntity profile;

}
