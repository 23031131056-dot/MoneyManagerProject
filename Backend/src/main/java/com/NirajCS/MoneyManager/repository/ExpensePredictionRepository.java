package com.NirajCS.MoneyManager.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.ExpensePredictionEntity;

@Repository
public interface ExpensePredictionRepository extends JpaRepository<ExpensePredictionEntity, Long> {

    /**
     * Get prediction for a specific date
     */
    Optional<ExpensePredictionEntity> findByProfileIdAndPredictionDate(Long profileId, LocalDate predictionDate);

    /**
     * Get predictions for date range
     */
    List<ExpensePredictionEntity> findByProfileIdAndPredictionDateBetweenOrderByPredictionDateDesc(
            Long profileId, LocalDate startDate, LocalDate endDate);

    /**
     * Get recent predictions
     */
    @Query(value = "SELECT * FROM tbl_expense_predictions WHERE profile_id = :profileId " +
            "ORDER BY prediction_date DESC LIMIT :limit", nativeQuery = true)
    List<ExpensePredictionEntity> getRecentPredictions(@Param("profileId") Long profileId, @Param("limit") int limit);

    /**
     * Get unvalidated predictions
     */
    @Query("SELECT p FROM ExpensePredictionEntity p WHERE p.profile.id = :profileId " +
            "AND p.predictionStatus = 'PENDING' ORDER BY p.predictionDate DESC")
    List<ExpensePredictionEntity> getPendingValidationPredictions(@Param("profileId") Long profileId);

    /**
     * Get predictions with high anomaly score
     */
    @Query("SELECT p FROM ExpensePredictionEntity p WHERE p.profile.id = :profileId " +
            "AND p.anomalyScore > :threshold ORDER BY p.anomalyScore DESC")
    List<ExpensePredictionEntity> getHighAnomalyPredictions(@Param("profileId") Long profileId, @Param("threshold") java.math.BigDecimal threshold);

    /**
     * Get high risk predictions
     */
    @Query("SELECT p FROM ExpensePredictionEntity p WHERE p.profile.id = :profileId " +
            "AND p.riskLevel = 'HIGH' ORDER BY p.predictionDate DESC")
    List<ExpensePredictionEntity> getHighRiskPredictions(@Param("profileId") Long profileId);

    /**
     * Calculate prediction accuracy
     */
    @Query("SELECT AVG(ABS(p.predictionError)) FROM ExpensePredictionEntity p " +
            "WHERE p.profile.id = :profileId AND p.predictionStatus = 'VALIDATED'")
    java.math.BigDecimal calculateAveragePredictionError(@Param("profileId") Long profileId);

    /**
     * Get predictions validated after date
     */
    List<ExpensePredictionEntity> findByProfileIdAndValidatedAtAfterOrderByValidatedAtDesc(
            Long profileId, java.time.LocalDateTime validatedAfter);

    /**
     * Count predictions for date range
     */
    long countByProfileIdAndPredictionDateBetween(Long profileId, LocalDate startDate, LocalDate endDate);
}
