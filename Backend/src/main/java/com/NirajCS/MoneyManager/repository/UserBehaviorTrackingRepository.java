package com.NirajCS.MoneyManager.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.UserBehaviorTrackingEntity;

@Repository
public interface UserBehaviorTrackingRepository extends JpaRepository<UserBehaviorTrackingEntity, Long> {

    /**
     * Find tracking data for a profile between dates
     */
    List<UserBehaviorTrackingEntity> findByProfileIdAndTrackingDateBetweenOrderByTrackingDateDesc(
            Long profileId, LocalDate startDate, LocalDate endDate);

    /**
     * Find tracking data for a specific date
     */
    Optional<UserBehaviorTrackingEntity> findByProfileIdAndTrackingDate(Long profileId, LocalDate trackingDate);

    /**
     * Get recent days tracking data
     */
    @Query("SELECT u FROM UserBehaviorTrackingEntity u WHERE u.profile.id = :profileId " +
            "ORDER BY u.trackingDate DESC LIMIT :limit")
    List<UserBehaviorTrackingEntity> findRecentTrackingData(@Param("profileId") Long profileId, @Param("limit") int limit);

    /**
     * Find anomalous days
     */
    List<UserBehaviorTrackingEntity> findByProfileIdAndIsAnomalousDayOrderByTrackingDateDesc(
            Long profileId, Boolean isAnomalousDay);

    /**
     * Find high spending days
     */
    @Query("SELECT u FROM UserBehaviorTrackingEntity u WHERE u.profile.id = :profileId " +
            "AND u.spendingPattern = 'HIGH_SPENDING' ORDER BY u.trackingDate DESC")
    List<UserBehaviorTrackingEntity> findHighSpendingDays(@Param("profileId") Long profileId);

    /**
     * Find impulse spending patterns
     */
    @Query("SELECT u FROM UserBehaviorTrackingEntity u WHERE u.profile.id = :profileId " +
            "AND u.spendingPattern = 'IMPULSE' ORDER BY u.trackingDate DESC")
    List<UserBehaviorTrackingEntity> findImpulseSpendingDays(@Param("profileId") Long profileId);

    /**
     * Get last N days of tracking data
     */
    @Query(value = "SELECT * FROM tbl_user_behavior_tracking WHERE profile_id = :profileId " +
            "ORDER BY tracking_date DESC LIMIT :days", nativeQuery = true)
    List<UserBehaviorTrackingEntity> getLastNDays(@Param("profileId") Long profileId, @Param("days") int days);

    /**
     * Get weekday vs weekend spending patterns
     */
    @Query("SELECT u FROM UserBehaviorTrackingEntity u WHERE u.profile.id = :profileId " +
            "AND u.dayType = :dayType ORDER BY u.trackingDate DESC")
    List<UserBehaviorTrackingEntity> findByDayType(@Param("profileId") Long profileId, @Param("dayType") String dayType);

    /**
     * Check if tracking data exists for date
     */
    boolean existsByProfileIdAndTrackingDate(Long profileId, LocalDate trackingDate);
}
