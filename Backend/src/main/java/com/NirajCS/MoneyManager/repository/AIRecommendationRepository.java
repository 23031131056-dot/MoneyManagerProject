package com.NirajCS.MoneyManager.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.NirajCS.MoneyManager.entity.AIRecommendationEntity;

public interface AIRecommendationRepository extends JpaRepository<AIRecommendationEntity, Long> {

    // Find recommendations by profile and applied status, ordered by priority
    List<AIRecommendationEntity> findByProfileIdAndIsAppliedOrderByPriorityDesc(Long profileId, Boolean isApplied);

    // Find active recommendations (not expired and not applied)
    @Query("SELECT r FROM AIRecommendationEntity r WHERE r.profile.id = :profileId " +
            "AND r.isApplied = false " +
            "AND (r.expiresAt IS NULL OR r.expiresAt > :now) " +
            "ORDER BY r.priority DESC, r.createdAt DESC")
    List<AIRecommendationEntity> findActiveRecommendations(@Param("profileId") Long profileId,
            @Param("now") LocalDateTime now);

    // Find recommendations by profile and category
    List<AIRecommendationEntity> findByProfileIdAndCategoryIdOrderByPriorityDesc(Long profileId, Long categoryId);

    // Find recommendations by profile and type
    List<AIRecommendationEntity> findByProfileIdAndRecommendationTypeOrderByCreatedAtDesc(Long profileId,
            String recommendationType);

    // Get top N recommendations for a profile
    @Query("SELECT r FROM AIRecommendationEntity r WHERE r.profile.id = :profileId " +
            "AND r.isApplied = false " +
            "ORDER BY r.priority DESC, r.createdAt DESC LIMIT :limit")
    List<AIRecommendationEntity> findTopNRecommendations(@Param("profileId") Long profileId,
            @Param("limit") int limit);
}
