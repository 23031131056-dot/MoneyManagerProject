package com.NirajCS.MoneyManager.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.BudgetRecommendationEntity;

/**
 * Repository for BudgetRecommendationEntity
 */
@Repository
public interface BudgetRecommendationRepository extends JpaRepository<BudgetRecommendationEntity, Long> {

    /**
     * Find recommendations by profile and applied status
     */
    List<BudgetRecommendationEntity> findByProfileIdAndApplied(Long profileId, Boolean applied);

    /**
     * Find recommendations ordered by priority
     */
    List<BudgetRecommendationEntity> findByProfileIdOrderByPriorityAsc(Long profileId);

    /**
     * Find active recommendations (not applied, within valid period)
     */
    @Query("SELECT b FROM BudgetRecommendationEntity b WHERE b.profile.id = :profileId " +
            "AND b.applied = false AND b.validUntil >= CURRENT_DATE " +
            "ORDER BY b.priority ASC")
    List<BudgetRecommendationEntity> findActiveRecommendations(@Param("profileId") Long profileId);

    /**
     * Find high priority recommendations
     */
    @Query("SELECT b FROM BudgetRecommendationEntity b WHERE b.profile.id = :profileId " +
            "AND b.priority <= 2 AND b.applied = false " +
            "ORDER BY b.priority ASC")
    List<BudgetRecommendationEntity> findHighPriorityRecommendations(@Param("profileId") Long profileId);

    /**
     * Find recommendations by category
     */
    List<BudgetRecommendationEntity> findByProfileIdAndCategoryId(Long profileId, Long categoryId);
}
