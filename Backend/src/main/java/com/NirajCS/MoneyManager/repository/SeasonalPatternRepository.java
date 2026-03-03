package com.NirajCS.MoneyManager.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.SeasonalPatternEntity;

/**
 * Repository for SeasonalPatternEntity
 */
@Repository
public interface SeasonalPatternRepository extends JpaRepository<SeasonalPatternEntity, Long> {

    /**
     * Find all seasonal patterns for a profile
     */
    List<SeasonalPatternEntity> findByProfileId(Long profileId);

    /**
     * Find specific seasonal pattern by name
     */
    Optional<SeasonalPatternEntity> findByProfileIdAndSeasonName(Long profileId, String seasonName);

    /**
     * Find patterns for a specific month
     */
    List<SeasonalPatternEntity> findByProfileIdAndMonth(Long profileId, Integer month);

    /**
     * Find patterns by season type
     */
    List<SeasonalPatternEntity> findByProfileIdAndSeasonType(Long profileId, String seasonType);

    /**
     * Find upcoming seasonal patterns
     */
    @Query("SELECT s FROM SeasonalPatternEntity s WHERE s.profile.id = :profileId " +
            "AND s.nextOccurrence >= :startDate AND s.nextOccurrence <= :endDate " +
            "ORDER BY s.nextOccurrence ASC")
    List<SeasonalPatternEntity> findUpcomingPatterns(
            @Param("profileId") Long profileId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /**
     * Find patterns with high spending
     */
    @Query("SELECT s FROM SeasonalPatternEntity s WHERE s.profile.id = :profileId " +
            "AND s.averageSpending > :threshold ORDER BY s.averageSpending DESC")
    List<SeasonalPatternEntity> findHighSpendingPatterns(
            @Param("profileId") Long profileId,
            @Param("threshold") java.math.BigDecimal threshold);
}
