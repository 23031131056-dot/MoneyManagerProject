package com.NirajCS.MoneyManager.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import io.micrometer.common.lang.NonNull;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tbl_user_ai_preferences")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAIPreferencesEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @NonNull
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false, unique = true)
    @NonNull
    private ProfileEntity profile;

    @NonNull
    @Builder.Default
    private Boolean enableAlerts = true;

    @NonNull
    @Column(length = 20)
    @Builder.Default
    private String alertFrequency = "REALTIME"; // REALTIME, DAILY, WEEKLY

    @Column(columnDefinition = "TEXT")
    private String categoryBudgets; // JSON string: {"Food": 5000, "Transport": 2000}

    @Column(columnDefinition = "TEXT")
    private String spendingGoals; // JSON string for user-defined goals

    @NonNull
    @Column(length = 20)
    @Builder.Default
    private String preferredAlertChannels = "IN_APP"; // EMAIL, IN_APP, BOTH

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
