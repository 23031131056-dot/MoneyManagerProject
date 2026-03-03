package com.NirajCS.MoneyManager.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NirajCS.MoneyManager.entity.MerchantEntity;

/**
 * Repository for merchant data access
 */
@Repository
public interface MerchantRepository extends JpaRepository<MerchantEntity, Long> {

    /**
     * Find merchant by profile and normalized name
     */
    Optional<MerchantEntity> findByProfileIdAndNormalizedName(Long profileId, String normalizedName);

    /**
     * Find all merchants for a profile ordered by total spent
     */
    List<MerchantEntity> findByProfileIdOrderByTotalSpentDesc(Long profileId);

    /**
     * Find merchants by profile and type
     */
    List<MerchantEntity> findByProfileIdAndMerchantType(Long profileId, String merchantType);

    /**
     * Get top N merchants by spending
     */
    @Query("SELECT m FROM MerchantEntity m WHERE m.profile.id = :profileId " +
            "ORDER BY m.totalSpent DESC")
    List<MerchantEntity> findTopMerchantsBySpending(@Param("profileId") Long profileId);

    /**
     * Find merchants with recent transactions
     */
    @Query("SELECT m FROM MerchantEntity m WHERE m.profile.id = :profileId " +
            "AND m.lastTransactionDate >= :sinceDate " +
            "ORDER BY m.lastTransactionDate DESC")
    List<MerchantEntity> findRecentMerchants(
            @Param("profileId") Long profileId,
            @Param("sinceDate") java.time.LocalDate sinceDate);
}
