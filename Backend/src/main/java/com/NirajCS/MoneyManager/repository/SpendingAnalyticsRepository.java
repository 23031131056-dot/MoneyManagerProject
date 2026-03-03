package com.NirajCS.MoneyManager.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.NirajCS.MoneyManager.entity.SpendingAnalyticsEntity;

public interface SpendingAnalyticsRepository extends JpaRepository<SpendingAnalyticsEntity, Long> {

    // Find analytics by profile, period type, and date range
    List<SpendingAnalyticsEntity> findByProfileIdAndPeriodAndPeriodStartBetweenOrderByPeriodStartDesc(
            Long profileId, String period, LocalDate startDate, LocalDate endDate);

    // Find analytics by profile and category for a specific period
    List<SpendingAnalyticsEntity> findByProfileIdAndCategoryIdAndPeriodOrderByPeriodStartDesc(
            Long profileId, Long categoryId, String period);

    // Find specific analytics record
    Optional<SpendingAnalyticsEntity> findByProfileIdAndCategoryIdAndPeriodAndPeriodStart(
            Long profileId, Long categoryId, String period, LocalDate periodStart);

    // Find all analytics for a profile in a period type
    List<SpendingAnalyticsEntity> findByProfileIdAndPeriodOrderByPeriodStartDesc(
            Long profileId, String period);

    // Get latest analytics for each category
    @Query("SELECT a FROM SpendingAnalyticsEntity a WHERE a.profile.id = :profileId " +
            "AND a.period = :period " +
            "AND a.periodStart = (SELECT MAX(a2.periodStart) FROM SpendingAnalyticsEntity a2 " +
            "WHERE a2.profile.id = :profileId AND a2.category.id = a.category.id AND a2.period = :period)")
    List<SpendingAnalyticsEntity> findLatestAnalyticsByCategory(@Param("profileId") Long profileId,
            @Param("period") String period);
}
