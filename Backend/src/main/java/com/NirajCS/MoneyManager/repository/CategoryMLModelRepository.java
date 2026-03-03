package com.NirajCS.MoneyManager.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.CategoryMLModelEntity;

/**
 * Repository for CategoryMLModelEntity
 * Provides data access for category-specific ML models
 */
@Repository
public interface CategoryMLModelRepository extends JpaRepository<CategoryMLModelEntity, Long> {

    /**
     * Find active model for specific category
     */
    @Query("SELECT c FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.category.id = :categoryId AND c.modelStatus = :modelStatus")
    Optional<CategoryMLModelEntity> findByProfileIdAndCategoryIdAndModelStatus(
            @Param("profileId") Long profileId,
            @Param("categoryId") Long categoryId,
            @Param("modelStatus") String modelStatus);

    /**
     * Find all active models for a profile
     */
    @Query("SELECT c FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.modelStatus = :modelStatus ORDER BY c.category.name")
    List<CategoryMLModelEntity> findByProfileIdAndModelStatus(
            @Param("profileId") Long profileId,
            @Param("modelStatus") String modelStatus);

    /**
     * Find models that need retraining
     */
    @Query("SELECT c FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.requiresRetrain = :requiresRetrain")
    List<CategoryMLModelEntity> findByProfileIdAndRequiresRetrain(
            @Param("profileId") Long profileId,
            @Param("requiresRetrain") Boolean requiresRetrain);

    /**
     * Find model by category name
     */
    @Query("SELECT c FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.category.name = :categoryName AND c.modelStatus = 'ACTIVE'")
    Optional<CategoryMLModelEntity> findByProfileIdAndCategoryName(
            @Param("profileId") Long profileId,
            @Param("categoryName") String categoryName);

    /**
     * Count active models for a profile
     */
    @Query("SELECT COUNT(c) FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.modelStatus = 'ACTIVE'")
    Long countActiveModelsByProfileId(@Param("profileId") Long profileId);

    /**
     * Find models older than specified days
     */
    @Query("SELECT c FROM CategoryMLModelEntity c WHERE c.profile.id = :profileId " +
            "AND c.daysSinceLastRetrain > :days")
    List<CategoryMLModelEntity> findStaleModels(
            @Param("profileId") Long profileId,
            @Param("days") Integer days);
}
