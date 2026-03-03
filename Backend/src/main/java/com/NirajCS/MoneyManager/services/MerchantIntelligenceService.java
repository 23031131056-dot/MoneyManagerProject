package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.NirajCS.MoneyManager.dto.MerchantDTO;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.entity.MerchantEntity;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.MerchantRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for merchant intelligence and tracking
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MerchantIntelligenceService {

    private final MerchantRepository merchantRepository;
    private final ProfileServices profileServices;

    /**
     * Get or create merchant for a profile
     */
    public MerchantEntity getOrCreateMerchant(String merchantName) {
        if (merchantName == null || merchantName.trim().isEmpty()) {
            return null;
        }

        ProfileEntity profile = profileServices.getCurrentProfile();
        String normalizedName = normalizeMerchantName(merchantName);

        return merchantRepository.findByProfileIdAndNormalizedName(profile.getId(), normalizedName)
                .orElseGet(() -> createNewMerchant(profile, merchantName, normalizedName));
    }

    /**
     * Create a new merchant
     */
    private MerchantEntity createNewMerchant(ProfileEntity profile, String merchantName, String normalizedName) {
        MerchantEntity merchant = MerchantEntity.builder()
                .profile(profile)
                .merchantName(merchantName)
                .normalizedName(normalizedName)
                .totalTransactions(0)
                .totalSpent(BigDecimal.ZERO)
                .build();

        MerchantEntity saved = merchantRepository.save(merchant);
        log.info("Created new merchant: {} for profile: {}", merchantName, profile.getId());
        return saved;
    }

    /**
     * Update merchant statistics after a transaction
     */
    public void updateMerchantStats(Long merchantId, BigDecimal amount, CategoryEntity category) {
        MerchantEntity merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new RuntimeException("Merchant not found"));

        // Update statistics
        merchant.setTotalTransactions(merchant.getTotalTransactions() + 1);
        merchant.setTotalSpent(merchant.getTotalSpent().add(amount));
        merchant.setAverageAmount(
                merchant.getTotalSpent().divide(
                        BigDecimal.valueOf(merchant.getTotalTransactions()),
                        2,
                        RoundingMode.HALF_UP));
        merchant.setLastTransactionDate(LocalDate.now());

        // Set default category if not set
        if (merchant.getDefaultCategory() == null && category != null) {
            merchant.setDefaultCategory(category);
        }

        merchantRepository.save(merchant);
        log.debug("Updated merchant stats: {}", merchant.getMerchantName());
    }

    /**
     * Get top merchants by spending
     */
    public List<MerchantDTO> getTopMerchants(int limit) {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<MerchantEntity> merchants = merchantRepository.findTopMerchantsBySpending(profile.getId());

        return merchants.stream()
                .limit(limit)
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all merchants for current profile
     */
    public List<MerchantDTO> getAllMerchants() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<MerchantEntity> merchants = merchantRepository.findByProfileIdOrderByTotalSpentDesc(profile.getId());

        return merchants.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Suggest category based on merchant history
     */
    public CategoryEntity suggestCategoryForMerchant(String merchantName) {
        if (merchantName == null || merchantName.trim().isEmpty()) {
            return null;
        }

        ProfileEntity profile = profileServices.getCurrentProfile();
        String normalizedName = normalizeMerchantName(merchantName);

        return merchantRepository.findByProfileIdAndNormalizedName(profile.getId(), normalizedName)
                .map(MerchantEntity::getDefaultCategory)
                .orElse(null);
    }

    /**
     * Get merchant spending breakdown by category
     */
    public Map<String, BigDecimal> getMerchantSpendingBreakdown() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        List<MerchantEntity> merchants = merchantRepository.findByProfileIdOrderByTotalSpentDesc(profile.getId());

        Map<String, BigDecimal> breakdown = new HashMap<>();
        for (MerchantEntity merchant : merchants) {
            String category = merchant.getDefaultCategory() != null
                    ? merchant.getDefaultCategory().getName()
                    : "Uncategorized";

            breakdown.merge(category, merchant.getTotalSpent(), BigDecimal::add);
        }

        return breakdown;
    }

    /**
     * Get recent merchants (last 30 days)
     */
    public List<MerchantDTO> getRecentMerchants() {
        ProfileEntity profile = profileServices.getCurrentProfile();
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);

        List<MerchantEntity> merchants = merchantRepository.findRecentMerchants(profile.getId(), thirtyDaysAgo);

        return merchants.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Normalize merchant name for matching
     */
    private String normalizeMerchantName(String merchantName) {
        return merchantName.trim().toLowerCase();
    }

    /**
     * Calculate spending trend
     */
    private String calculateSpendingTrend(MerchantEntity merchant) {
        // Simplified trend calculation
        // In real implementation, would compare recent vs historical spending
        if (merchant.getTotalTransactions() < 3) {
            return "INSUFFICIENT_DATA";
        }

        // Placeholder logic
        return "STABLE";
    }

    /**
     * Convert entity to DTO
     */
    private MerchantDTO convertToDTO(MerchantEntity entity) {
        Integer daysSince = entity.getLastTransactionDate() != null
                ? (int) ChronoUnit.DAYS.between(entity.getLastTransactionDate(), LocalDate.now())
                : null;

        return MerchantDTO.builder()
                .id(entity.getId())
                .merchantName(entity.getMerchantName())
                .merchantType(entity.getMerchantType())
                .defaultCategory(entity.getDefaultCategory() != null
                        ? entity.getDefaultCategory().getName()
                        : null)
                .defaultCategoryId(entity.getDefaultCategory() != null
                        ? entity.getDefaultCategory().getId()
                        : null)
                .totalTransactions(entity.getTotalTransactions())
                .totalSpent(entity.getTotalSpent())
                .averageAmount(entity.getAverageAmount())
                .lastTransactionDate(entity.getLastTransactionDate())
                .location(entity.getLocation())
                .spendingTrend(calculateSpendingTrend(entity))
                .daysSinceLastTransaction(daysSince)
                .build();
    }
}
