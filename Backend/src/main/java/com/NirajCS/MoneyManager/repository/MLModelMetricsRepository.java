package com.NirajCS.MoneyManager.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.MLModelMetricsEntity;

@Repository
public interface MLModelMetricsRepository extends JpaRepository<MLModelMetricsEntity, Long> {

    /**
     * Get active model for a profile
     */
    @Query("SELECT m FROM MLModelMetricsEntity m WHERE m.profile.id = :profileId " +
            "AND m.modelStatus = 'ACTIVE' ORDER BY m.updatedAt DESC LIMIT 1")
    Optional<MLModelMetricsEntity> getActiveModel(@Param("profileId") Long profileId);

    /**
     * Get latest model regardless of status
     */
    @Query("SELECT m FROM MLModelMetricsEntity m WHERE m.profile.id = :profileId " +
            "ORDER BY m.createdAt DESC LIMIT 1")
    Optional<MLModelMetricsEntity> getLatestModel(@Param("profileId") Long profileId);

    /**
     * Get model by type
     */
    @Query("SELECT m FROM MLModelMetricsEntity m WHERE m.profile.id = :profileId " +
            "AND m.modelType = :modelType AND m.modelStatus = 'ACTIVE' ORDER BY m.createdAt DESC LIMIT 1")
    Optional<MLModelMetricsEntity> getModelByType(@Param("profileId") Long profileId, @Param("modelType") String modelType);

    /**
     * Get all models for a profile
     */
    List<MLModelMetricsEntity> findByProfileIdOrderByCreatedAtDesc(Long profileId);

    /**
     * Find models that need retraining
     */
    @Query("SELECT m FROM MLModelMetricsEntity m WHERE m.profile.id = :profileId AND m.requiresRetrain = true")
    List<MLModelMetricsEntity> findModelsNeedingRetrain(@Param("profileId") Long profileId);

    /**
     * Check if model exists for profile
     */
    boolean existsByProfileIdAndModelStatus(Long profileId, String modelStatus);

    /**
     * Get models created after specific date
     */
    List<MLModelMetricsEntity> findByProfileIdAndCreatedAtAfterOrderByCreatedAtDesc(Long profileId, LocalDateTime date);
}
